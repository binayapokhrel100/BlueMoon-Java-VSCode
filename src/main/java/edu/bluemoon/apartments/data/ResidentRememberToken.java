package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record ResidentRememberToken(
        String selector,
        long userId,
        String validatorHash,
        LocalDateTime expiresAt
) {
}