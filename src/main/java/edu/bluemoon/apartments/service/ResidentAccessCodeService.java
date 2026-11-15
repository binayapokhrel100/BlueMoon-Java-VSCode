package edu.bluemoon.apartments.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;

import edu.bluemoon.apartments.data.AdminResidentDao;
import edu.bluemoon.apartments.data.ResidentAccessCode;
import edu.bluemoon.apartments.data.ResidentAccessCodeDao;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResidentAccessCodeService {
    private static final String ACTIVATION = "ACTIVATION";
    private static final String PASSWORD_RESET = "PASSWORD_RESET";

    private final ResidentAccessCodeDao accessCodeDao;
    private final AdminResidentDao adminResidentDao;
    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();
    private final SecureRandom secureRandom = new SecureRandom();

    public ResidentAccessCodeService(
            ResidentAccessCodeDao accessCodeDao,
            AdminResidentDao adminResidentDao) {
        this.accessCodeDao = accessCodeDao;
        this.adminResidentDao = adminResidentDao;
    }

    @Transactional
    public String issueActivationCode(long residentId, long adminId) {
        var resident = adminResidentDao.findResidentForEdit(residentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Resident account not found."));

        if (resident.active()) {
            throw new IllegalStateException(
                    "This resident account is already active.");
        }

        return issueCode(residentId, ACTIVATION, 30, adminId);
    }

    @Transactional
    public String issuePasswordResetCode(long residentId, long adminId) {
        var resident = adminResidentDao.findResidentForEdit(residentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Resident account not found."));

        if (!resident.active()) {
            throw new IllegalStateException(
                    "Activate this resident account before issuing a password reset code.");
        }

        return issueCode(residentId, PASSWORD_RESET, 15, adminId);
    }

    private String issueCode(
            long residentId,
            String purpose,
            int expiresInMinutes,
            long adminId) {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        String rawCode = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        String codeHash = sha256(rawCode);

        accessCodeDao.revokeUnusedCodes(residentId, purpose);
        accessCodeDao.createCode(
                residentId,
                codeHash,
                purpose,
                expiresInMinutes,
                adminId);

        // Show this raw code to the authorized staff member once.
        return rawCode;
    }

    @Transactional
    public boolean completePasswordSetup(
            String email,
            String rawCode,
            String newPassword,
            String purpose) {
        String normalizedPurpose = normalizePurpose(purpose);

        if (email == null || email.isBlank()
                || rawCode == null || rawCode.isBlank()
                || newPassword == null
                || newPassword.length() < 8
                || newPassword.length() > 64) {
            return false;
        }

        ResidentAccessCode accessCode = accessCodeDao
                .findUsableCodeForUpdate(email.trim(), normalizedPurpose)
                .orElse(null);

        if (accessCode == null) {
            return false;
        }

        byte[] submittedHash = sha256(rawCode.trim())
                .getBytes(StandardCharsets.US_ASCII);
        byte[] storedHash = accessCode.codeHash()
                .trim()
                .getBytes(StandardCharsets.US_ASCII);

        if (!MessageDigest.isEqual(submittedHash, storedHash)) {
            accessCodeDao.recordFailedAttempt(accessCode.id());
            return false;
        }

        String passwordHash = passwordEncoder.encode(newPassword);

        if (!accessCodeDao.updateResidentPassword(
                accessCode.userId(),
                passwordHash,
                normalizedPurpose)) {
            return false;
        }

        accessCodeDao.markCodeUsed(accessCode.id());
        return true;
    }

    private String normalizePurpose(String purpose) {
        if (purpose == null) {
            throw new IllegalArgumentException("Choose an account action.");
        }

        String normalized = purpose.trim().toUpperCase(Locale.ROOT);

        if (!ACTIVATION.equals(normalized)
                && !PASSWORD_RESET.equals(normalized)) {
            throw new IllegalArgumentException("Invalid account action.");
        }

        return normalized;
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));

            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable.", exception);
        }
    }
}