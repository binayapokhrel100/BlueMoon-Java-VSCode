package edu.bluemoon.apartments.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import edu.bluemoon.apartments.data.BillingCharge;
import edu.bluemoon.apartments.data.BillingChargeDao;
import edu.bluemoon.apartments.data.PetBillingSummary;
import edu.bluemoon.apartments.data.ResidentPetDao;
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
    private final ResidentPetDao residentPetDao;

    public BillingChargeService(
            BillingChargeDao billingChargeDao,
            ResidentPetDao residentPetDao) {
        this.billingChargeDao = billingChargeDao;
        this.residentPetDao = residentPetDao;
    }

    public List<BillingCharge> chargesForMonth(LocalDate month) {
        billingChargeDao.ensureDefaultsForMonth(month);
        return billingChargeDao.findForMonth(month);
    }

    /**
     * Returns the shared monthly charges plus this resident's pet fees.
     */
    public List<BillingCharge> chargesForResidentMonth(
            LocalDate month,
            long residentId) {
        LocalDate billingMonth = month.withDayOfMonth(1);

        List<BillingCharge> charges =
                new ArrayList<>(chargesForMonth(billingMonth));

        PetBillingSummary petSummary =
                residentPetDao.billingSummaryForResident(
                        residentId,
                        billingMonth);

        BigDecimal deposit = zeroIfNull(petSummary.petDeposit())
                .multiply(BigDecimal.valueOf(
                        petSummary.petsApprovedThisMonth()));

        BigDecimal monthlyPetRent = zeroIfNull(
                        petSummary.monthlyPetRent())
                .multiply(BigDecimal.valueOf(
                        petSummary.approvedPetCount()));

        if (deposit.signum() > 0) {
            charges.add(new BillingCharge(
                    "pet_deposit",
                    "Pet deposit",
                    deposit));
        }

        if (monthlyPetRent.signum() > 0) {
            charges.add(new BillingCharge(
                    "monthly_pet_rent",
                    "Monthly pet rent",
                    monthlyPetRent));
        }

        return List.copyOf(charges);
    }

    @Transactional
    public void updateAmount(
            LocalDate month,
            String chargeKey,
            BigDecimal amount) {
        if (chargeKey == null
                || !ALLOWED_CHARGE_KEYS.contains(chargeKey)) {
            throw new IllegalArgumentException(
                    "That charge could not be found.");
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

    private BigDecimal zeroIfNull(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }
}