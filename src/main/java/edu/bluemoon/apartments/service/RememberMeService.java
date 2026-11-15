package edu.bluemoon.apartments.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

import edu.bluemoon.apartments.data.ResidentAccount;
import edu.bluemoon.apartments.data.ResidentRememberTokenDao;
import edu.bluemoon.apartments.data.UserDao;
import org.springframework.stereotype.Service;

@Service
public class RememberMeService {
    private static final int TOKEN_LIFETIME_DAYS = 30;

    private final ResidentRememberTokenDao tokenDao;
    private final UserDao userDao;
    private final SecureRandom secureRandom = new SecureRandom();

    public RememberMeService(
            ResidentRememberTokenDao tokenDao,
            UserDao userDao) {
        this.tokenDao = tokenDao;
        this.userDao = userDao;
    }

    /**
     * Creates a persistent login token.
     * Store the returned value only in a secure browser cookie.
     */
    public String createToken(long userId) {
        String selector = randomValue(16);
        String validator = randomValue(32);
        LocalDateTime expiresAt =
                LocalDateTime.now().plusDays(TOKEN_LIFETIME_DAYS);

        tokenDao.create(
                selector,
                userId,
                sha256(validator),
                expiresAt);

        return selector + ":" + validator;
    }

    /**
     * Checks a browser cookie and returns its active user, if valid.
     */
    public Optional<ResidentAccount> authenticateCookie(String cookieValue) {
        if (cookieValue == null || cookieValue.isBlank()) {
            return Optional.empty();
        }

        String[] parts = cookieValue.split(":", 2);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            return Optional.empty();
        }

        String selector = parts[0];
        String submittedValidatorHash = sha256(parts[1]);

        var token = tokenDao.findUsableBySelector(selector);

        if (token.isEmpty()) {
            return Optional.empty();
        }

        byte[] submittedHash = submittedValidatorHash
                .getBytes(StandardCharsets.US_ASCII);
        byte[] storedHash = token.get().validatorHash()
                .getBytes(StandardCharsets.US_ASCII);

        if (!MessageDigest.isEqual(submittedHash, storedHash)) {
            tokenDao.deleteBySelector(selector);
            return Optional.empty();
        }

        Optional<ResidentAccount> account = userDao.findById(token.get().userId())
                .filter(ResidentAccount::active);

        if (account.isEmpty()) {
            tokenDao.deleteBySelector(selector);
            return Optional.empty();
        }

        tokenDao.updateLastUsed(selector);
        return account;
    }

    public void revokeToken(String cookieValue) {
        if (cookieValue == null || cookieValue.isBlank()) {
            return;
        }

        String[] parts = cookieValue.split(":", 2);
        if (parts.length == 2 && !parts[0].isBlank()) {
            tokenDao.deleteBySelector(parts[0]);
        }
    }

    public void revokeAllForUser(long userId) {
        tokenDao.deleteAllForUser(userId);
    }

    private String randomValue(int byteCount) {
        byte[] bytes = new byte[byteCount];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));

            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable.",
                    exception);
        }
    }
}