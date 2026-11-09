package edu.bluemoon.apartments.data;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ApartmentInspectionDao {
    private final JdbcTemplate jdbcTemplate;

    public ApartmentInspectionDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<ApartmentInspectionRecord> findAllInspections() {
        String sql = """
                SELECT i.id,
                       i.apartment_id,
                       a.unit_number,
                       i.resident_id,
                       CASE
                           WHEN u.id IS NULL THEN 'Former resident'
                           ELSE CONCAT(u.first_name, ' ', u.last_name)
                       END AS resident_name,
                       i.lease_id,
                       i.trigger_type,
                       i.status,
                       i.inspection_notes,
                       i.resolution_notes,
                       i.created_at,
                       i.inspected_at,
                       i.approved_at
                FROM apartment_move_out_inspections i
                JOIN apartments a ON a.id = i.apartment_id
                LEFT JOIN users u ON u.id = i.resident_id
                ORDER BY
                    CASE i.status
                        WHEN 'awaiting_inspection' THEN 1
                        WHEN 'awaiting_approval' THEN 2
                        WHEN 'on_hold' THEN 3
                        ELSE 4
                    END,
                    i.created_at DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new ApartmentInspectionRecord(
                rs.getLong("id"),
                rs.getLong("apartment_id"),
                rs.getString("unit_number"),
                rs.getObject("resident_id", Long.class),
                rs.getString("resident_name"),
                rs.getObject("lease_id", Long.class),
                rs.getString("trigger_type"),
                rs.getString("status"),
                rs.getString("inspection_notes"),
                rs.getString("resolution_notes"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("inspected_at") == null
                        ? null
                        : rs.getTimestamp("inspected_at").toLocalDateTime(),
                rs.getTimestamp("approved_at") == null
                        ? null
                        : rs.getTimestamp("approved_at").toLocalDateTime()));
    }

    public void createPendingInspection(
            long apartmentId,
            Long residentId,
            Long leaseId,
            String triggerType,
            Long adminId) {
        String sql = """
                INSERT INTO apartment_move_out_inspections (
                    apartment_id,
                    resident_id,
                    lease_id,
                    trigger_type,
                    status,
                    created_by_admin_id
                )
                VALUES (?, ?, ?, ?, 'awaiting_inspection', ?)
                """;

        jdbcTemplate.update(
                sql,
                apartmentId,
                residentId,
                leaseId,
                triggerType,
                adminId);
    }

    public int recordInspection(
            long inspectionId,
            String inspectionNotes,
            long adminId) {
        String sql = """
                UPDATE apartment_move_out_inspections
                SET status = 'awaiting_approval',
                    inspection_notes = ?,
                    inspected_by_admin_id = ?,
                    inspected_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND status = 'awaiting_inspection'
                """;

        return jdbcTemplate.update(
                sql,
                inspectionNotes,
                adminId,
                inspectionId);
    }

    public int approveInspection(
            long inspectionId,
            String resolutionNotes,
            long adminId) {
        String sql = """
                UPDATE apartment_move_out_inspections
                SET status = 'approved',
                    resolution_notes = ?,
                    approved_by_admin_id = ?,
                    approved_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND status = 'awaiting_approval'
                """;

        return jdbcTemplate.update(
                sql,
                resolutionNotes,
                adminId,
                inspectionId);
    }

    public int putInspectionOnHold(
            long inspectionId,
            String resolutionNotes,
            long adminId) {
        String sql = """
                UPDATE apartment_move_out_inspections
                SET status = 'on_hold',
                    resolution_notes = ?,
                    approved_by_admin_id = ?
                WHERE id = ?
                  AND status IN ('awaiting_inspection', 'awaiting_approval')
                """;

        return jdbcTemplate.update(
                sql,
                resolutionNotes,
                adminId,
                inspectionId);
    }

    public int resumeInspection(long inspectionId, String repairNotes) {
        String sql = """
                UPDATE apartment_move_out_inspections
                SET status = 'awaiting_inspection',
                    resolution_notes = CONCAT_WS(
                        E'\\n\\n',
                        NULLIF(resolution_notes, ''),
                        'Hold cleared: ' || ?
                    ),
                    inspection_notes = NULL,
                    inspected_by_admin_id = NULL,
                    inspected_at = NULL,
                    approved_by_admin_id = NULL,
                    approved_at = NULL
                WHERE id = ?
                  AND status = 'on_hold'
                """;

        return jdbcTemplate.update(sql, repairNotes, inspectionId);
    }

    public boolean isApartmentClearedForOccupancy(long apartmentId) {
        String sql = """
                SELECT NOT EXISTS (
                    SELECT 1
                    FROM apartment_move_out_inspections
                    WHERE apartment_id = ?
                      AND status <> 'approved'
                )
                """;

        Boolean cleared = jdbcTemplate.queryForObject(
                sql,
                Boolean.class,
                apartmentId);

        return Boolean.TRUE.equals(cleared);
    }
}