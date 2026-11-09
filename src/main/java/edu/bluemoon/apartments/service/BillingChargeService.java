package edu.bluemoon.apartments.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import edu.bluemoon.apartments.data.BillingCharge;
import edu.bluemoon.apartments.data.BillingChargeDao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BillingChargeService {
    private static final Set<String> ALLOWED_CHARGE_KEYS = Set.of(
            "service",
            "stormwater",
            "trash",
            "sewer",
            "water_base",
            "water_usage",
            "washer_dryer",
            "valet_trash",
            "liability_insurance",
            "pest_control",
            "package_fee",
            "owners_association",
            "amenity");

    private final BillingChargeDao billingChargeDao;

    public BillingChargeService(BillingChargeDao billingChargeDao) {
        this.billingChargeDao = billingChargeDao;
    }

    public java.util.List<BillingCharge> chargesForMonth(LocalDate month) {
        billingChargeDao.ensureDefaultsForMonth(month);
        return billingChargeDao.findForMonth(month);
    }

    @Transactional
    public void updateAmount(
            LocalDate month,
            String chargeKey,
            BigDecimal amount) {
        if (chargeKey == null || !ALLOWED_CHARGE_KEYS.contains(chargeKey)) {
            throw new IllegalArgumentException("That charge could not be found.");
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Charge amounts must be zero or greater.");
        }

        billingChargeDao.ensureDefaultsForMonth(month);

        int updatedRows = billingChargeDao.updateAmount(
                month,
                chargeKey,
                amount);

        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "The charge amount could not be saved.");
        }
    }
}