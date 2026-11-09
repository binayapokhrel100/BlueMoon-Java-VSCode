package edu.bluemoon.apartments.data;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class AdminManagementDao {
    private final JdbcTemplate jdbcTemplate;

    public AdminManagementDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public AdminManagementSummary getSummary() {
        String sql = """
                SELECT
                    COUNT(*) AS administrator_accounts,
                    COALESCE(SUM(
                        CASE WHEN u.is_active = TRUE THEN 1 ELSE 0 END
                    ), 0) AS active_administrators,
                    COUNT(DISTINCT p.assigned_role) AS assigned_roles
                FROM admin_employee_profiles p
                JOIN users u ON u.id = p.user_id
                WHERE LOWER(u.role) IN ('admin', 'super_admin')
                """;

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) ->
                new AdminManagementSummary(
                        rs.getLong("administrator_accounts"),
                        rs.getLong("active_administrators"),
                        rs.getLong("assigned_roles")
                ));
    }

    public List<AdminEmployeeRecord> findAdministrators() {
        String sql = """
                SELECT
                    u.id AS user_id,
                    p.employee_id,
                    u.first_name,
                    u.last_name,
                    u.email,
                    p.assigned_role,
                    u.is_active,
                    p.created_at
                FROM admin_employee_profiles p
                JOIN users u ON u.id = p.user_id
                WHERE LOWER(u.role) IN ('admin', 'super_admin')
                ORDER BY p.employee_id
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Timestamp createdAt = rs.getTimestamp("created_at");

            return new AdminEmployeeRecord(
                    rs.getLong("user_id"),
                    rs.getString("employee_id"),
                    rs.getString("first_name"),
                    rs.getString("last_name"),
                    rs.getString("email"),
                    rs.getString("assigned_role"),
                    rs.getBoolean("is_active"),
                    createdAt == null ? null : createdAt.toLocalDateTime()
            );
        });
    }

    public Optional<AdminEmployeeRecord> findAdministrator(long userId) {
        String sql = """
                SELECT
                    u.id AS user_id,
                    p.employee_id,
                    u.first_name,
                    u.last_name,
                    u.email,
                    p.assigned_role,
                    u.is_active,
                    p.created_at
                FROM admin_employee_profiles p
                JOIN users u ON u.id = p.user_id
                WHERE u.id = ?
                  AND LOWER(u.role) IN ('admin', 'super_admin')
                """;

        List<AdminEmployeeRecord> results = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {
                    Timestamp createdAt = rs.getTimestamp("created_at");

                    return new AdminEmployeeRecord(
                            rs.getLong("user_id"),
                            rs.getString("employee_id"),
                            rs.getString("first_name"),
                            rs.getString("last_name"),
                            rs.getString("email"),
                            rs.getString("assigned_role"),
                            rs.getBoolean("is_active"),
                            createdAt == null ? null : createdAt.toLocalDateTime()
                    );
                },
                userId
        );

        return results.stream().findFirst();
    }

    public boolean emailExists(String email) {
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM users
                WHERE LOWER(email) = LOWER(?)
                """,
                Integer.class,
                email
        );

        return count != null && count > 0;
    }

    public boolean employeeIdExists(String employeeId) {
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM admin_employee_profiles
                WHERE employee_id = ?
                """,
                Integer.class,
                employeeId
        );

        return count != null && count > 0;
    }

    public long createAdminUser(
            String firstName,
            String lastName,
            String email,
            String passwordHash
    ) {
        String sql = """
                INSERT INTO users (
                    first_name,
                    last_name,
                    email,
                    password_hash,
                    role,
                    is_active
                )
                VALUES (?, ?, ?, ?, 'admin', TRUE)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        PreparedStatementCreator statementCreator = connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    sql,
                    Statement.RETURN_GENERATED_KEYS
            );
            statement.setString(1, firstName);
            statement.setString(2, lastName);
            statement.setString(3, email);
            statement.setString(4, passwordHash);
            return statement;
        };

        jdbcTemplate.update(statementCreator, keyHolder);

        Map<String, Object> generatedKeys = keyHolder.getKeys();
        Object generatedIdValue = null;

        if (generatedKeys != null) {
            for (Map.Entry<String, Object> entry : generatedKeys.entrySet()) {
                if ("ID".equalsIgnoreCase(entry.getKey())) {
                    generatedIdValue = entry.getValue();
                    break;
                }
            }
        }

        if (!(generatedIdValue instanceof Number generatedId)) {
            throw new IllegalStateException(
                    "The administrator account could not be created."
            );
        }

        return generatedId.longValue();
    }

    public void createEmployeeProfile(
            long userId,
            String employeeId,
            String assignedRole,
            long createdBy
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO admin_employee_profiles (
                    user_id,
                    employee_id,
                    assigned_role,
                    created_by
                )
                VALUES (?, ?, ?, ?)
                """,
                userId,
                employeeId,
                assignedRole,
                createdBy
        );
    }

    public int updateAssignedRole(long userId, String assignedRole) {
        return jdbcTemplate.update(
                """
                UPDATE admin_employee_profiles
                SET assigned_role = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE user_id = ?
                """,
                assignedRole,
                userId
        );
    }

    public int updateAccountStatus(long userId, boolean active) {
        return jdbcTemplate.update(
                """
                UPDATE users
                SET is_active = ?
                WHERE id = ?
                  AND LOWER(role) IN ('admin', 'super_admin')
                """,
                active,
                userId
        );
    }

    public void addRoleHistory(
            long administratorId,
            Long changedBy,
            String previousRole,
            String newRole,
            String action,
            String reason
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO admin_role_history (
                    administrator_id,
                    changed_by,
                    previous_role,
                    new_role,
                    action,
                    reason
                )
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                administratorId,
                changedBy,
                previousRole,
                newRole,
                action,
                reason
        );
    }

    public List<AdminRoleHistoryRecord> findRecentRoleHistory(int limit) {
        String sql = """
                SELECT
                    h.id,
                    h.administrator_id,
                    CONCAT(u.first_name, ' ', u.last_name) AS administrator_name,
                    h.changed_by,
                    h.previous_role,
                    h.new_role,
                    h.action,
                    h.reason,
                    h.created_at
                FROM admin_role_history h
                JOIN users u ON u.id = h.administrator_id
                ORDER BY h.created_at DESC, h.id DESC
                LIMIT ?
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Timestamp createdAt = rs.getTimestamp("created_at");

            return new AdminRoleHistoryRecord(
                    rs.getLong("id"),
                    rs.getLong("administrator_id"),
                    rs.getString("administrator_name"),
                    nullableLong(rs, "changed_by"),
                    rs.getString("previous_role"),
                    rs.getString("new_role"),
                    rs.getString("action"),
                    rs.getString("reason"),
                    createdAt == null ? null : createdAt.toLocalDateTime()
            );
        }, limit);
    }

    public void addSecurityEvent(
            String eventSource,
            String eventType,
            String outcome,
            String accountEmail,
            Long administratorId,
            Long actorId,
            String ipAddress,
            String details
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO admin_security_events (
                    event_source,
                    event_type,
                    outcome,
                    account_email,
                    administrator_id,
                    actor_id,
                    ip_address,
                    details
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                eventSource,
                eventType,
                outcome,
                accountEmail,
                administratorId,
                actorId,
                ipAddress,
                details
        );
    }

    public List<AdminSecurityEventRecord> findRecentSecurityEvents(
            LocalDateTime since,
            int limit
    ) {
        String sql = """
                SELECT
                    id,
                    event_source,
                    event_type,
                    outcome,
                    account_email,
                    administrator_id,
                    actor_id,
                    ip_address,
                    details,
                    created_at
                FROM admin_security_events
                WHERE created_at >= ?
                ORDER BY created_at DESC, id DESC
                LIMIT ?
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {
                    Timestamp createdAt = rs.getTimestamp("created_at");

                    return new AdminSecurityEventRecord(
                            rs.getLong("id"),
                            rs.getString("event_source"),
                            rs.getString("event_type"),
                            rs.getString("outcome"),
                            rs.getString("account_email"),
                            nullableLong(rs, "administrator_id"),
                            nullableLong(rs, "actor_id"),
                            rs.getString("ip_address"),
                            rs.getString("details"),
                            createdAt == null ? null : createdAt.toLocalDateTime()
                    );
                },
                Timestamp.valueOf(since),
                limit
        );
    }

    public int recordFailedLogin(
            long administratorId,
            LocalDateTime windowStartedAt,
            LocalDateTime lastFailedAt,
            int failedAttempts,
            LocalDateTime lockedUntil
    ) {
        return jdbcTemplate.update(
                """
                MERGE INTO admin_auth_lockouts (
                    administrator_id,
                    failed_attempts,
                    window_started_at,
                    last_failed_at,
                    locked_until,
                    updated_at
                )
                KEY (administrator_id)
                VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                """,
                administratorId,
                failedAttempts,
                timestampOrNull(windowStartedAt),
                timestampOrNull(lastFailedAt),
                timestampOrNull(lockedUntil)
        );
    }

    public Optional<LocalDateTime> findLockoutUntil(long administratorId) {
        List<Timestamp> values = jdbcTemplate.query(
                """
                SELECT locked_until
                FROM admin_auth_lockouts
                WHERE administrator_id = ?
                """,
                (rs, rowNum) -> rs.getTimestamp("locked_until"),
                administratorId
        );

        return values.stream()
                .filter(value -> value != null)
                .map(Timestamp::toLocalDateTime)
                .findFirst();
    }

    public int clearLockout(long administratorId) {
        return jdbcTemplate.update(
                """
                DELETE FROM admin_auth_lockouts
                WHERE administrator_id = ?
                """,
                administratorId
        );
    }

    private Long nullableLong(
            java.sql.ResultSet rs,
            String columnName
    ) throws java.sql.SQLException {
        Object value = rs.getObject(columnName);
        return value instanceof Number number ? number.longValue() : null;
    }

    private Timestamp timestampOrNull(LocalDateTime value) {
        return value == null ? null : Timestamp.valueOf(value);
    }
}