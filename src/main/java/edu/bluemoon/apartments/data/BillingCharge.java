package edu.bluemoon.apartments.data;

import java.math.BigDecimal;

public record BillingCharge(
        String chargeKey,
        String description,
        BigDecimal amount) {
}