package edu.bluemoon.apartments.data;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TenantHistoryDao {
    private final JdbcTemplate jdbcTemplate;

    public TenantHistoryDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<TenantHistoryResident> findAllResidents() {
        String sql = """
                SELECT u.id,
                       u.first_name,
                       u.last_name,
                       u.email,
                       u.phone,
                       a.unit_number,
                       u.is_active,
                       u.created_at
                FROM users u
                LEFT JOIN apartments a ON a.id = u.apartment_id
                WHERE LOWER(u.role) = 'resident'
                ORDER BY u.is_active DESC, u.last_name, u.first_name
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Timestamp createdAt = rs.getTimestamp("created_at");

            return new TenantHistoryResident(
                    rs.getLong("id"),
                    rs.getString("first_name"),
                    rs.getString("last_name"),
                    rs.getString("email"),
                    rs.getString("phone"),
                    rs.getString("unit_number"),
                    rs.getBoolean("is_active"),
                    createdAt == null ? null : createdAt.toLocalDateTime()
            );
        });
    }

    public Optional<TenantHistoryResident> findResident(long residentId) {
        String sql = """
                SELECT u.id,
                       u.first_name,
                       u.last_name,
                       u.email,
                       u.phone,
                       a.unit_number,
                       u.is_active,
                       u.created_at
                FROM users u
                LEFT JOIN apartments a ON a.id = u.apartment_id
                WHERE u.id = ?
                  AND LOWER(u.role) = 'resident'
                """;

        List<TenantHistoryResident> residents = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {
                    Timestamp createdAt = rs.getTimestamp("created_at");

                    return new TenantHistoryResident(
                            rs.getLong("id"),
                            rs.getString("first_name"),
                            rs.getString("last_name"),
                            rs.getString("email"),
                            rs.getString("phone"),
                            rs.getString("unit_number"),
                            rs.getBoolean("is_active"),
                            createdAt == null ? null : createdAt.toLocalDateTime()
                    );
                },
                residentId
        );

        return residents.stream().findFirst();
    }

    /**
     * Returns a combined activity timeline for one resident.
     * Events from all source tables are sorted newest first.
     */
    public List<TenantHistoryEvent> findEvents(long residentId) {
        List<TenantHistoryEvent> events = new ArrayList<>();

        String accountSql = """
                SELECT u.created_at AS event_at,
                       'Account' AS category,
                       'Resident account created' AS event_name,
                       u.email AS details,
                       CAST(NULL AS DECIMAL(10,2)) AS amount
                FROM users u
                WHERE u.id = ?
                  AND LOWER(u.role) = 'resident'
                """;
        events.addAll(queryEvents(accountSql, residentId));

        String leaseSql = """
                SELECT CAST(l.start_date AS TIMESTAMP) AS event_at,
                       'Lease' AS category,
                       'Lease effective date' AS event_name,
                       CONCAT(
                           CONCAT('Lease #', CAST(l.id AS VARCHAR)),
                           CONCAT(
                               CONCAT(', Unit ', a.unit_number),
                               CONCAT(
                                   ', current status: ',
                                   l.status
                               )
                           )
                       ) AS details,
                       l.monthly_rent AS amount
                FROM leases l
                JOIN apartments a ON a.id = l.apartment_id
                WHERE l.resident_id = ?
                """;
        events.addAll(queryEvents(leaseSql, residentId));

        String renewalSql = """
                SELECT h.created_at AS event_at,
                       'Lease Renewal' AS category,
                       'Lease expiration extended' AS event_name,
                       CONCAT(
                           CONCAT(
                               CONCAT(
                                   'Lease #',
                                   CAST(h.lease_id AS VARCHAR)
                               ),
                               CONCAT(
                                   ': ',
                                   CAST(h.previous_end_date AS VARCHAR)
                               )
                           ),
                           CONCAT(
                               CONCAT(
                                   ' → ',
                                   CAST(h.new_end_date AS VARCHAR)
                               ),
                               CONCAT('. ', h.renewal_notes)
                           )
                       ) AS details,
                       CAST(NULL AS DECIMAL(10,2)) AS amount
                FROM lease_renewal_history h
                WHERE h.resident_id = ?
                """;
        events.addAll(queryEvents(renewalSql, residentId));

        String transferSql = """
                SELECT h.created_at AS event_at,
                       'Transfer' AS category,
                       'Apartment transfer' AS event_name,
                       CONCAT(
                           CONCAT(
                               CONCAT(
                                   'Unit ',
                                   previous_apartment.unit_number
                               ),
                               CONCAT(
                                   ' → Unit ',
                                   new_apartment.unit_number
                               )
                           ),
                           CONCAT('. ', h.reason)
                       ) AS details,
                       h.monthly_rent AS amount
                FROM apartment_transfer_history h
                JOIN apartments previous_apartment
                  ON previous_apartment.id = h.previous_apartment_id
                JOIN apartments new_apartment
                  ON new_apartment.id = h.new_apartment_id
                WHERE h.resident_id = ?
                """;
        events.addAll(queryEvents(transferSql, residentId));

        String paymentSql = """
                SELECT p.paid_at AS event_at,
                       'Rent Payment' AS category,
                       CONCAT('Payment ', p.status) AS event_name,
                       CONCAT(
                           CONCAT(
                               CONCAT(
                                   'Payment month: ',
                                   CAST(p.payment_month AS VARCHAR)
                               ),
                               CONCAT(
                                   '; method: ',
                                   p.payment_method
                               )
                           ),
                           CONCAT(
                               '; confirmation: ',
                               p.confirmation_number
                           )
                       ) AS details,
                       p.amount AS amount
                FROM payments p
                WHERE p.resident_id = ?
                """;
        events.addAll(queryEvents(paymentSql, residentId));

        String maintenanceSql = """
                SELECT m.created_at AS event_at,
                       'Maintenance' AS category,
                       CONCAT('Request ', m.status) AS event_name,
                       CONCAT(
                           CONCAT(
                               CONCAT(m.request_number, ' · ', m.category),
                               CONCAT(
                                   CASE
                                       WHEN m.location_detail IS NULL
                                           OR TRIM(m.location_detail) = ''
                                       THEN ''
                                       ELSE CONCAT(
                                           ' · ',
                                           m.location_detail
                                       )
                                   END,
                                   ': '
                               )
                           ),
                           SUBSTRING(m.description, 1, 500)
                       ) AS details,
                       CAST(NULL AS DECIMAL(10,2)) AS amount
                FROM maintenance_requests m
                WHERE m.resident_id = ?
                """;
        events.addAll(queryEvents(maintenanceSql, residentId));

        String maintenanceUpdateSql = """
                SELECT mu.created_at AS event_at,
                       'Maintenance' AS category,
                       CONCAT('Request update: ', mu.status) AS event_name,
                       CONCAT(
                           CONCAT(m.request_number, ': '),
                           mu.message
                       ) AS details,
                       CAST(NULL AS DECIMAL(10,2)) AS amount
                FROM maintenance_updates mu
                JOIN maintenance_requests m ON m.id = mu.request_id
                WHERE m.resident_id = ?
                """;
        events.addAll(queryEvents(maintenanceUpdateSql, residentId));

        String inspectionSql = """
                SELECT COALESCE(
                           i.approved_at,
                           i.inspected_at,
                           i.created_at
                       ) AS event_at,
                       'Move-Out Inspection' AS category,
                       CONCAT('Inspection ', i.status) AS event_name,
                       CONCAT(
                           CONCAT(
                               CONCAT(
                                   'Unit ',
                                   a.unit_number
                               ),
                               CONCAT(
                                   '; trigger: ',
                                   i.trigger_type
                               )
                           ),
                           CONCAT(
                               CASE
                                   WHEN i.inspection_notes IS NULL
                                       OR TRIM(i.inspection_notes) = ''
                                   THEN ''
                                   ELSE CONCAT(
                                       '; findings: ',
                                       i.inspection_notes
                                   )
                               END,
                               CASE
                                   WHEN i.resolution_notes IS NULL
                                       OR TRIM(i.resolution_notes) = ''
                                   THEN ''
                                   ELSE CONCAT(
                                       '; resolution: ',
                                       i.resolution_notes
                                   )
                               END
                           )
                       ) AS details,
                       CAST(NULL AS DECIMAL(10,2)) AS amount
                FROM apartment_move_out_inspections i
                JOIN apartments a ON a.id = i.apartment_id
                WHERE i.resident_id = ?
                """;
        events.addAll(queryEvents(inspectionSql, residentId));

        String settlementSql = """
                SELECT s.created_at AS event_at,
                       'Security Deposit Settlement' AS category,
                       'Settlement draft created' AS event_name,
                       CONCAT(
                           CONCAT(
                               CONCAT('Lease #', CAST(s.lease_id AS VARCHAR)),
                               CONCAT(
                                   '; status: ',
                                   s.status
                               )
                           ),
                           CONCAT(
                               '; deposit: ',
                               CAST(s.deposit_amount AS VARCHAR)
                           )
                       ) AS details,
                       s.deposit_amount AS amount
                FROM lease_security_deposit_settlements s
                WHERE s.resident_id = ?
                """;
        events.addAll(queryEvents(settlementSql, residentId));

        String settlementApprovalSql = """
                SELECT s.approved_at AS event_at,
                       'Security Deposit Settlement' AS category,
                       'Settlement approved' AS event_name,
                       CONCAT(
                           CONCAT('Settlement #', CAST(s.id AS VARCHAR)),
                           CONCAT(
                               '; deductions: ',
                               CAST(s.deductions_amount AS VARCHAR)
                           )
                       ) AS details,
                       s.refund_amount AS amount
                FROM lease_security_deposit_settlements s
                WHERE s.resident_id = ?
                  AND s.approved_at IS NOT NULL
                """;
        events.addAll(queryEvents(settlementApprovalSql, residentId));

        String refundSql = """
                SELECT s.refund_recorded_at AS event_at,
                       'Security Deposit Settlement' AS category,
                       'Refund recorded as paid' AS event_name,
                       CONCAT(
                           CONCAT(
                               'Settlement #',
                               CAST(s.id AS VARCHAR)
                           ),
                           CONCAT(
                               '; reference: ',
                               s.refund_reference
                           )
                       ) AS details,
                       s.refund_amount AS amount
                FROM lease_security_deposit_settlements s
                WHERE s.resident_id = ?
                  AND s.refund_recorded_at IS NOT NULL
                """;
        events.addAll(queryEvents(refundSql, residentId));

        String deductionSql = """
                SELECT d.created_at AS event_at,
                       'Security Deposit Deduction' AS category,
                       d.category AS event_name,
                       CONCAT(
                           CONCAT(
                               CONCAT(
                                   'Settlement #',
                                   CAST(d.settlement_id AS VARCHAR)
                               ),
                               ': '
                           ),
                           d.description
                       ) AS details,
                       d.amount AS amount
                FROM lease_security_deposit_deduction_items d
                JOIN lease_security_deposit_settlements s
                  ON s.id = d.settlement_id
                WHERE s.resident_id = ?
                """;
        events.addAll(queryEvents(deductionSql, residentId));

        String archiveSql = """
                SELECT e.archived_at AS event_at,
                       'Tenancy & Archive' AS category,
                       'Resident account archived' AS event_name,
                       e.reason AS details,
                       CAST(NULL AS DECIMAL(10,2)) AS amount
                FROM tenant_archive_events e
                WHERE e.resident_id = ?
                """;
        events.addAll(queryEvents(archiveSql, residentId));

        events.sort(
                Comparator.comparing(
                        TenantHistoryEvent::eventAt,
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
        );

        return events;
    }

    private List<TenantHistoryEvent> queryEvents(String sql, long residentId) {
        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {
                    Timestamp eventAt = rs.getTimestamp("event_at");

                    return new TenantHistoryEvent(
                            eventAt == null ? null : eventAt.toLocalDateTime(),
                            rs.getString("category"),
                            rs.getString("event_name"),
                            rs.getString("details"),
                            rs.getBigDecimal("amount")
                    );
                },
                residentId
        );
    }
}