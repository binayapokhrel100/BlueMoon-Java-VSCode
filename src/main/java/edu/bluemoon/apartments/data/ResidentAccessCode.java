package edu.bluemoon.apartments.data;

import java.time.LocalDateTime;

public record ResidentAccessCode(
        long id,
        long userId,
        String codeHash,
        String purpose,
        LocalDateTime expiresAt,
        int failedAttempts
) {}