package edu.bluemoon.apartments.data;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class BillingChargeDao {
    private final JdbcTemplate jdbcTemplate;

    public BillingChargeDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void ensureDefaultsForMonth(LocalDate month) {
        LocalDate chargeMonth = month.withDayOfMonth(1);

        for (DefaultCharge charge : defaultCharges()) {
            jdbcTemplate.update(
                    """
                    INSERT INTO monthly_charge_settings (
                        charge_month, charge_key, description, amount
                    )
                    VALUES (?, ?, ?, ?)
                    ON CONFLICT (charge_month, charge_key) DO NOTHING
                    """,
                    Date.valueOf(chargeMonth),
                    charge.chargeKey(),
                    charge.description(),
                    charge.amount());
        }
    }

    public List<BillingCharge> findForMonth(LocalDate month) {
        LocalDate chargeMonth = month.withDayOfMonth(1);

        return jdbcTemplate.query(
                """
                SELECT charge_key, description, amount
                FROM monthly_charge_settings
                WHERE charge_month = ?
                ORDER BY charge_key
                """,
                (rs, rowNum) -> new BillingCharge(
                        rs.getString("charge_key"),
                        rs.getString("description"),
                        rs.getBigDecimal("amount")),
                Date.valueOf(chargeMonth));
    }

    public int updateAmount(
            LocalDate month,
            String chargeKey,
            BigDecimal amount) {
        LocalDate chargeMonth = month.withDayOfMonth(1);

        return jdbcTemplate.update(
                """
                UPDATE monthly_charge_settings
                SET amount = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE charge_month = ?
                  AND charge_key = ?
                """,
                amount,
                Date.valueOf(chargeMonth),
                chargeKey);
    }

    private List<DefaultCharge> defaultCharges() {
        return List.of(
                new DefaultCharge("service", "Service charge", "2.00"),
                new DefaultCharge("stormwater", "Stormwater", "6.00"),
                new DefaultCharge("trash", "Trash Fee", "25.00"),
                new DefaultCharge("sewer", "Sewer Charge", "20.00"),
                new DefaultCharge("water_base", "Water Base Charge", "3.00"),
                new DefaultCharge("water_usage", "Water Charge", "5.00"),
                new DefaultCharge("washer_dryer", "Washer/Dryer", "50.00"),
                new DefaultCharge("valet_trash", "Valet Trash", "35.00"),
                new DefaultCharge(
                        "liability_insurance",
                        "Liability Insurance RLL",
                        "0.00"),
                new DefaultCharge(
                        "pest_control",
                        "Pest Control Service",
                        "0.00"),
                new DefaultCharge("package_fee", "Package Fee", "0.00"),
                new DefaultCharge(
                        "owners_association",
                        "Owner's Association Dues",
                        "5.00"),
                new DefaultCharge("amenity", "Amenity Fee", "10.00"));
    }

    private record DefaultCharge(
            String chargeKey,
            String description,
            BigDecimal amount) {
        private DefaultCharge(
                String chargeKey,
                String description,
                String amount) {
            this(
                    chargeKey,
                    description,
                    new BigDecimal(amount));
        }
    }
}