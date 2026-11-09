package edu.bluemoon.apartments.data;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class PaymentMethodDao {
    private static final Set<String> ALLOWED_METHOD_TYPES = Set.of(
            "credit_card",
            "debit_card",
            "checking_account");

    private final JdbcTemplate jdbcTemplate;

    public PaymentMethodDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<PaymentMethod> findForResident(long residentId) {
        String sql = """
                SELECT id,
                       COALESCE(method_type, 'credit_card') AS method_type,
                       card_brand,
                       last_four,
                       expiry_month,
                       expiry_year,
                       is_default,
                       created_at
                FROM resident_payment_methods
                WHERE resident_id = ?
                ORDER BY is_default DESC, created_at DESC
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapPaymentMethod(rs),
                residentId);
    }

    public Optional<PaymentMethod> findForResident(
            long residentId,
            long methodId) {
        String sql = """
                SELECT id,
                       COALESCE(method_type, 'credit_card') AS method_type,
                       card_brand,
                       last_four,
                       expiry_month,
                       expiry_year,
                       is_default,
                       created_at
                FROM resident_payment_methods
                WHERE resident_id = ?
                  AND id = ?
                """;

        List<PaymentMethod> methods = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapPaymentMethod(rs),
                residentId,
                methodId);

        return methods.stream().findFirst();
    }

    /**
     * Compatibility overload for existing code.
     * Methods added through this overload are saved as credit cards.
     */
    @Transactional
    public PaymentMethod addForResident(
            long residentId,
            String cardBrand,
            String lastFour,
            int expiryMonth,
            int expiryYear,
            boolean makeDefault) {
        return addForResident(
                residentId,
                "credit_card",
                cardBrand,
                lastFour,
                expiryMonth,
                expiryYear,
                makeDefault);
    }

    @Transactional
    public PaymentMethod addForResident(
            long residentId,
            String methodType,
            String cardBrand,
            String lastFour,
            Integer expiryMonth,
            Integer expiryYear,
            boolean makeDefault) {
        String normalizedType = normalizeMethodType(methodType);

        if (cardBrand == null || cardBrand.isBlank()) {
            throw new IllegalArgumentException(
                    "A payment method name is required.");
        }

        if (lastFour == null || !lastFour.matches("\\d{4}")) {
            throw new IllegalArgumentException(
                    "The last four digits must contain exactly four numbers.");
        }

        boolean checkingAccount =
                "checking_account".equals(normalizedType);

        if (checkingAccount) {
            if (expiryMonth != null || expiryYear != null) {
                throw new IllegalArgumentException(
                        "Checking accounts do not use a card expiration date.");
            }
        } else if (expiryMonth == null
                || expiryYear == null
                || expiryMonth < 1
                || expiryMonth > 12) {
            throw new IllegalArgumentException(
                    "A valid card expiration date is required.");
        }

        // Assign final values for use inside the prepared statement lambda.
        final Integer savedExpiryMonth =
                checkingAccount ? null : expiryMonth;
        final Integer savedExpiryYear =
                checkingAccount ? null : expiryYear;

        Integer methodCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM resident_payment_methods
                WHERE resident_id = ?
                """,
                Integer.class,
                residentId);

        boolean firstMethod = methodCount == null || methodCount == 0;
        boolean shouldBeDefault = firstMethod || makeDefault;

        if (shouldBeDefault) {
            jdbcTemplate.update(
                    """
                    UPDATE resident_payment_methods
                    SET is_default = FALSE
                    WHERE resident_id = ?
                    """,
                    residentId);
        }

        String sql = """
                INSERT INTO resident_payment_methods (
                    resident_id,
                    method_type,
                    card_brand,
                    last_four,
                    expiry_month,
                    expiry_year,
                    is_default
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        PreparedStatementCreator creator = connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    sql,
                    Statement.RETURN_GENERATED_KEYS);

            statement.setLong(1, residentId);
            statement.setString(2, normalizedType);
            statement.setString(3, cardBrand);
            statement.setString(4, lastFour);

            if (savedExpiryMonth == null) {
                statement.setNull(5, java.sql.Types.INTEGER);
            } else {
                statement.setInt(5, savedExpiryMonth);
            }

            if (savedExpiryYear == null) {
                statement.setNull(6, java.sql.Types.INTEGER);
            } else {
                statement.setInt(6, savedExpiryYear);
            }

            statement.setBoolean(7, shouldBeDefault);
            return statement;
        };

        jdbcTemplate.update(creator, keyHolder);

        Map<String, Object> generatedKeys = keyHolder.getKeys();

        Object generatedId = generatedKeys == null
                ? null
                : generatedKeys.entrySet().stream()
                        .filter(entry ->
                                "ID".equalsIgnoreCase(entry.getKey()))
                        .map(Map.Entry::getValue)
                        .findFirst()
                        .orElse(null);

        if (!(generatedId instanceof Number id)) {
            throw new IllegalStateException(
                    "The demo payment method was not saved.");
        }

        return findForResident(residentId, id.longValue())
                .orElseThrow(() -> new IllegalStateException(
                        "The saved payment method could not be loaded."));
    }

    @Transactional
    public boolean setDefault(long residentId, long methodId) {
        if (findForResident(residentId, methodId).isEmpty()) {
            return false;
        }

        jdbcTemplate.update(
                """
                UPDATE resident_payment_methods
                SET is_default = FALSE
                WHERE resident_id = ?
                """,
                residentId);

        return jdbcTemplate.update(
                """
                UPDATE resident_payment_methods
                SET is_default = TRUE
                WHERE resident_id = ?
                  AND id = ?
                """,
                residentId,
                methodId) == 1;
    }

    @Transactional
    public boolean delete(long residentId, long methodId) {
        Optional<PaymentMethod> existing =
                findForResident(residentId, methodId);

        if (existing.isEmpty()) {
            return false;
        }

        jdbcTemplate.update(
                """
                DELETE FROM resident_payment_methods
                WHERE resident_id = ?
                  AND id = ?
                """,
                residentId,
                methodId);

        if (existing.get().defaultMethod()) {
            List<Long> nextMethods = jdbcTemplate.query(
                    """
                    SELECT id
                    FROM resident_payment_methods
                    WHERE resident_id = ?
                    ORDER BY created_at DESC
                    FETCH FIRST 1 ROW ONLY
                    """,
                    (rs, rowNum) -> rs.getLong("id"),
                    residentId);

            if (!nextMethods.isEmpty()) {
                jdbcTemplate.update(
                        """
                        UPDATE resident_payment_methods
                        SET is_default = TRUE
                        WHERE resident_id = ?
                          AND id = ?
                        """,
                        residentId,
                        nextMethods.get(0));
            }
        }

        return true;
    }

    public Optional<PaymentMethod> findDefaultForResident(long residentId) {
        List<PaymentMethod> methods = jdbcTemplate.query(
                """
                SELECT id,
                       COALESCE(method_type, 'credit_card') AS method_type,
                       card_brand,
                       last_four,
                       expiry_month,
                       expiry_year,
                       is_default,
                       created_at
                FROM resident_payment_methods
                WHERE resident_id = ?
                  AND is_default = TRUE
                FETCH FIRST 1 ROW ONLY
                """,
                (rs, rowNum) -> mapPaymentMethod(rs),
                residentId);

        return methods.stream().findFirst();
    }

    private PaymentMethod mapPaymentMethod(
            java.sql.ResultSet rs) throws java.sql.SQLException {
        return new PaymentMethod(
                rs.getLong("id"),
                rs.getString("method_type"),
                rs.getString("card_brand"),
                rs.getString("last_four"),
                rs.getObject("expiry_month", Integer.class),
                rs.getObject("expiry_year", Integer.class),
                rs.getBoolean("is_default"),
                rs.getTimestamp("created_at").toLocalDateTime());
    }

    private String normalizeMethodType(String methodType) {
        String normalized = methodType == null
                ? ""
                : methodType.trim().toLowerCase();

        if (!ALLOWED_METHOD_TYPES.contains(normalized)) {
            throw new IllegalArgumentException(
                    "Choose credit card, debit card, or checking account.");
        }

        return normalized;
    }
}