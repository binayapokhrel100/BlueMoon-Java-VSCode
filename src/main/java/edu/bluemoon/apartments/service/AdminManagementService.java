package edu.bluemoon.apartments.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import edu.bluemoon.apartments.data.AdminEmployeeRecord;
import edu.bluemoon.apartments.data.AdminManagementDao;
import edu.bluemoon.apartments.data.AdminManagementSummary;
import edu.bluemoon.apartments.data.AdminRoleHistoryRecord;
import edu.bluemoon.apartments.data.AdminSecurityEventRecord;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Service
public class AdminManagementService {
    private static final Set<String> ALLOWED_ROLES = Set.of(
            "Super Admin",
            "Property Manager",
            "Leasing Manager",
            "Maintenance Manager",
            "Finance Manager",
            "Resident Services Manager",
            "Administrator"
    );

    private final AdminManagementDao adminManagementDao;
    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public AdminManagementService(AdminManagementDao adminManagementDao) {
        this.adminManagementDao = adminManagementDao;
    }

    public AdminManagementSummary summary() {
        return adminManagementDao.getSummary();
    }

    public List<AdminEmployeeRecord> administrators() {
        return adminManagementDao.findAdministrators();
    }

    public List<AdminRoleHistoryRecord> recentRoleHistory() {
        return adminManagementDao.findRecentRoleHistory(100);
    }

    public List<AdminSecurityEventRecord> recentSecurityEvents(
            int reportingWindowDays,
            int limit
    ) {
        if (reportingWindowDays != 1
                && reportingWindowDays != 7
                && reportingWindowDays != 30
                && reportingWindowDays != 90) {
            throw new IllegalArgumentException(
                    "Choose a valid security reporting window.");
        }

        if (limit != 25 && limit != 50 && limit != 100 && limit != 200) {
            throw new IllegalArgumentException(
                    "Choose a valid security timeline limit.");
        }

        return adminManagementDao.findRecentSecurityEvents(
                java.time.LocalDateTime.now().minusDays(reportingWindowDays),
                limit
        );
    }

    @Transactional
    public AdminEmployeeRecord createAdministrator(
            String firstName,
            String lastName,
            String email,
            String assignedRole,
            String password,
            String confirmPassword,
            String reason,
            long actorId,
            String ipAddress
    ) {
        String cleanFirstName = required(firstName, "Enter the employee's first name.");
        String cleanLastName = required(lastName, "Enter the employee's last name.");
        String cleanEmail = required(email, "Enter the employee's work email.")
                .toLowerCase(Locale.ROOT);
        String cleanRole = required(assignedRole, "Choose an administrator role.");
        String cleanReason = required(reason, "Enter the reason for creating this account.");

        if (!cleanEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException(
                    "Enter a valid work email address.");
        }

        validateRole(cleanRole);
        validatePassword(password);

        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException(
                    "The password and confirmation do not match.");
        }

        if (cleanReason.length() > 2000) {
            throw new IllegalArgumentException(
                    "The reason must be 2,000 characters or fewer.");
        }

        if (adminManagementDao.emailExists(cleanEmail)) {
            throw new IllegalArgumentException(
                    "An account already exists with that email address.");
        }

        long newUserId = adminManagementDao.createAdminUser(
                cleanFirstName,
                cleanLastName,
                cleanEmail,
                passwordEncoder.encode(password)
        );

        String employeeId = String.format(
                Locale.ROOT,
                "BM-EMP-%05d",
                newUserId
        );

        if (adminManagementDao.employeeIdExists(employeeId)) {
            throw new IllegalStateException(
                    "The employee ID is already in use. Try creating the account again.");
        }

        adminManagementDao.createEmployeeProfile(
                newUserId,
                employeeId,
                cleanRole,
                actorId
        );

        adminManagementDao.addRoleHistory(
                newUserId,
                actorId,
                null,
                cleanRole,
                "admin_created",
                cleanReason
        );

        adminManagementDao.addSecurityEvent(
                "Administrator Management",
                "administrator_created",
                "Success",
                cleanEmail,
                newUserId,
                actorId,
                ipAddress,
                "Created employee account " + employeeId
        );

        return adminManagementDao.findAdministrator(newUserId)
                .orElseThrow(() -> new IllegalStateException(
                        "The administrator account was created but could not be loaded."));
    }

    @Transactional
    public void changeRole(
            long administratorId,
            String newRole,
            String reason,
            long actorId,
            String ipAddress
    ) {
        String cleanRole = required(newRole, "Choose a new administrator role.");
        String cleanReason = required(reason, "Enter the reason for changing this role.");

        validateRole(cleanRole);
        validateReasonLength(cleanReason);

        AdminEmployeeRecord administrator = findAdministrator(administratorId);

        if (administrator.userId() == actorId) {
            throw new IllegalArgumentException(
                    "You cannot change your own administrator role.");
        }

        if (administrator.assignedRole().equals(cleanRole)) {
            throw new IllegalArgumentException(
                    "The administrator already has that role.");
        }

        if ("Super Admin".equals(administrator.assignedRole())
                && !"Super Admin".equals(cleanRole)) {
            ensureAnotherActiveSuperAdminExists(administrator);
        }

        int updatedRows = adminManagementDao.updateAssignedRole(
                administratorId,
                cleanRole
        );

        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "The administrator role could not be updated.");
        }

        adminManagementDao.addRoleHistory(
                administratorId,
                actorId,
                administrator.assignedRole(),
                cleanRole,
                "role_changed",
                cleanReason
        );

        adminManagementDao.addSecurityEvent(
                "Administrator Management",
                "administrator_role_changed",
                "Success",
                administrator.email(),
                administratorId,
                actorId,
                ipAddress,
                "Role changed from " + administrator.assignedRole()
                        + " to " + cleanRole
        );
    }

    @Transactional
    public void changeAccountStatus(
            long administratorId,
            boolean active,
            String reason,
            long actorId,
            String ipAddress
    ) {
        String cleanReason = required(
                reason,
                "Enter the reason for changing this account's status."
        );
        validateReasonLength(cleanReason);

        AdminEmployeeRecord administrator = findAdministrator(administratorId);

        if (administrator.userId() == actorId && !active) {
            throw new IllegalArgumentException(
                    "You cannot deactivate your own account.");
        }

        if (administrator.active() == active) {
            throw new IllegalArgumentException(
                    active
                            ? "This administrator account is already active."
                            : "This administrator account is already inactive."
            );
        }

        if (!active && "Super Admin".equals(administrator.assignedRole())) {
            ensureAnotherActiveSuperAdminExists(administrator);
        }

        int updatedRows = adminManagementDao.updateAccountStatus(
                administratorId,
                active
        );

        if (updatedRows != 1) {
            throw new IllegalStateException(
                    "The administrator account status could not be updated.");
        }

        String action = active
                ? "account_activated"
                : "account_deactivated";

        adminManagementDao.addRoleHistory(
                administratorId,
                actorId,
                administrator.assignedRole(),
                administrator.assignedRole(),
                action,
                cleanReason
        );

        adminManagementDao.addSecurityEvent(
                "Administrator Management",
                action,
                "Success",
                administrator.email(),
                administratorId,
                actorId,
                ipAddress,
                "Account status changed to "
                        + (active ? "Active" : "Inactive")
        );
    }

    private AdminEmployeeRecord findAdministrator(long administratorId) {
        return adminManagementDao.findAdministrator(administratorId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "The administrator account could not be found."));
    }

    private void ensureAnotherActiveSuperAdminExists(
            AdminEmployeeRecord administrator
    ) {
        long otherActiveSuperAdmins = adminManagementDao.findAdministrators()
                .stream()
                .filter(AdminEmployeeRecord::active)
                .filter(record -> "Super Admin".equals(record.assignedRole()))
                .filter(record -> record.userId() != administrator.userId())
                .count();

        if (otherActiveSuperAdmins == 0) {
            throw new IllegalArgumentException(
                    "The only active Super Admin cannot be demoted or deactivated.");
        }
    }

    private void validateRole(String role) {
        if (!ALLOWED_ROLES.contains(role)) {
            throw new IllegalArgumentException(
                    "Choose one of the available administrator roles.");
        }
    }

    private void validatePassword(String password) {
        if (password == null) {
            throw new IllegalArgumentException(
                    "Enter an initial password.");
        }

        int byteLength = password.getBytes(StandardCharsets.UTF_8).length;

        boolean valid = byteLength >= 12
                && byteLength <= 72
                && password.matches("(?s).*\\p{Lu}.*")
                && password.matches("(?s).*\\p{Ll}.*")
                && password.matches("(?s).*\\d.*")
                && password.matches("(?s).*[^\\p{L}\\p{N}].*");

        if (!valid) {
            throw new IllegalArgumentException(
                    "The password must be 12–72 UTF-8 bytes and include "
                            + "an uppercase letter, a lowercase letter, "
                            + "a number, and a special character.");
        }
    }

    private String required(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }

        return value.trim();
    }

    private void validateReasonLength(String reason) {
        if (reason.length() > 2000) {
            throw new IllegalArgumentException(
                    "The reason must be 2,000 characters or fewer.");
        }
    }
}