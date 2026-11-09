package edu.bluemoon.apartments.service;

import java.util.Optional;

import edu.bluemoon.apartments.data.ResidentAccount;
import edu.bluemoon.apartments.data.UserDao;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserDao userDao;
    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    public Optional<ResidentAccount> authenticate(
            String email,
            String rawPassword
    ) {
        if (email == null || rawPassword == null
                || email.isBlank() || rawPassword.isBlank()) {
            return Optional.empty();
        }

        return userDao.findByEmail(email.trim())
                .filter(ResidentAccount::active)
                .filter(user -> passwordEncoder.matches(
                        rawPassword,
                        user.passwordHash()
                ));
    }

    public Optional<ResidentAccount> authenticateAdmin(
            String email,
            String employeeId,
            String rawPassword
    ) {
        if (email == null || employeeId == null || rawPassword == null
                || email.isBlank() || employeeId.isBlank()
                || rawPassword.isBlank()) {
            return Optional.empty();
        }

        return userDao.findAdminByEmailAndEmployeeId(
                        email.trim(),
                        employeeId.trim()
                )
                .filter(ResidentAccount::active)
                .filter(user -> passwordEncoder.matches(
                        rawPassword,
                        user.passwordHash()
                ));
    }

    public boolean changePassword(
            long userId,
            String currentPassword,
            String newPassword
    ) {
        if (currentPassword == null || newPassword == null
                || currentPassword.isBlank() || newPassword.isBlank()) {
            return false;
        }

        return userDao.findById(userId)
                .filter(ResidentAccount::active)
                .filter(user -> passwordEncoder.matches(
                        currentPassword,
                        user.passwordHash()
                ))
                .map(user -> userDao.updatePasswordHash(
                        userId,
                        passwordEncoder.encode(newPassword)
                ))
                .orElse(false);
    }
}