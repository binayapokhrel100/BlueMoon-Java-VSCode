package edu.bluemoon.apartments.web;

import java.util.List;
import java.util.Set;

import edu.bluemoon.apartments.data.AdminEmployeeRecord;
import edu.bluemoon.apartments.service.AdminManagementService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/administrators")
public class AdminManagementController {
    private static final List<String> ADMIN_ROLES = List.of(
            "Super Admin",
            "Property Manager",
            "Leasing Manager",
            "Maintenance Manager",
            "Finance Manager",
            "Resident Services Manager",
            "Administrator"
    );

    private static final Set<String> ALLOWED_TABS = Set.of(
            "directory",
            "create",
            "roles",
            "history",
            "status",
            "security"
    );

    private final AdminManagementService adminManagementService;

    public AdminManagementController(
            AdminManagementService adminManagementService
    ) {
        this.adminManagementService = adminManagementService;
    }

    @GetMapping
    public String showAdministratorManagement(
            String tab,
            HttpSession session,
            Model model
    ) {
        if (!isSuperAdmin(session)) {
            return "redirect:/login";
        }

        String selectedTab = tab == null || !ALLOWED_TABS.contains(tab)
                ? "directory"
                : tab;

        model.addAttribute("adminName", session.getAttribute("userName"));
        model.addAttribute("activePage", "administrator-management");
        model.addAttribute("selectedTab", selectedTab);
        model.addAttribute("roles", ADMIN_ROLES);
        model.addAttribute("summary", adminManagementService.summary());
        model.addAttribute(
                "administrators",
                adminManagementService.administrators()
        );
        model.addAttribute(
                "roleHistory",
                adminManagementService.recentRoleHistory()
        );
        model.addAttribute(
                "securityEvents",
                adminManagementService.recentSecurityEvents(7, 100)
        );

        if (!model.containsAttribute("createForm")) {
            model.addAttribute("createForm", new AdminCreateForm());
        }
        if (!model.containsAttribute("roleChangeForm")) {
            model.addAttribute("roleChangeForm", new AdminRoleChangeForm());
        }
        if (!model.containsAttribute("statusForm")) {
            model.addAttribute("statusForm", new AdminStatusForm());
        }

        return "admin-administrator-management";
    }

    @PostMapping("/create")
    public String createAdministrator(
            @ModelAttribute("createForm") AdminCreateForm form,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        if (!isSuperAdmin(session)) {
            return "redirect:/login";
        }

        if (!form.isAuthorized()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Confirm that this employee is authorized to receive administrator access."
            );
            redirectAttributes.addFlashAttribute("createForm", form);
            return "redirect:/admin/administrators?tab=create";
        }

        try {
            AdminEmployeeRecord created = adminManagementService.createAdministrator(
                    form.getFirstName(),
                    form.getLastName(),
                    form.getEmail(),
                    form.getAssignedRole(),
                    form.getPassword(),
                    form.getConfirmPassword(),
                    form.getReason(),
                    currentUserId(session),
                    request.getRemoteAddr()
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Administrator account created for "
                            + created.fullName()
                            + " (" + created.employeeId() + ")."
            );
            return "redirect:/admin/administrators?tab=directory";

        } catch (DataIntegrityViolationException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "The account could not be created. Check that the email and employee ID are unique."
            );
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );
        }

        redirectAttributes.addFlashAttribute("createForm", form);
        return "redirect:/admin/administrators?tab=create";
    }

    @PostMapping("/change-role")
    public String changeAdministratorRole(
            @ModelAttribute("roleChangeForm") AdminRoleChangeForm form,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        if (!isSuperAdmin(session)) {
            return "redirect:/login";
        }

        if (!form.isAuthorized()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Confirm that this role assignment is authorized."
            );
            redirectAttributes.addFlashAttribute("roleChangeForm", form);
            return "redirect:/admin/administrators?tab=roles";
        }

        if (form.getAdministratorId() == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Select an administrator."
            );
            redirectAttributes.addFlashAttribute("roleChangeForm", form);
            return "redirect:/admin/administrators?tab=roles";
        }

        try {
            adminManagementService.changeRole(
                    form.getAdministratorId(),
                    form.getNewRole(),
                    form.getReason(),
                    currentUserId(session),
                    request.getRemoteAddr()
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "The administrator role was updated."
            );
            return "redirect:/admin/administrators?tab=roles";

        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );
            redirectAttributes.addFlashAttribute("roleChangeForm", form);
            return "redirect:/admin/administrators?tab=roles";
        }
    }

    @PostMapping("/change-status")
    public String changeAdministratorStatus(
            @ModelAttribute("statusForm") AdminStatusForm form,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        if (!isSuperAdmin(session)) {
            return "redirect:/login";
        }

        if (!form.isAuthorized()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Confirm that this account status change is authorized."
            );
            redirectAttributes.addFlashAttribute("statusForm", form);
            return "redirect:/admin/administrators?tab=status";
        }

        if (form.getAdministratorId() == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Select an administrator."
            );
            redirectAttributes.addFlashAttribute("statusForm", form);
            return "redirect:/admin/administrators?tab=status";
        }

        try {
            adminManagementService.changeAccountStatus(
                    form.getAdministratorId(),
                    form.isActive(),
                    form.getReason(),
                    currentUserId(session),
                    request.getRemoteAddr()
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "The administrator account status was updated."
            );
            return "redirect:/admin/administrators?tab=status";

        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );
            redirectAttributes.addFlashAttribute("statusForm", form);
            return "redirect:/admin/administrators?tab=status";
        }
    }

    private boolean isSuperAdmin(HttpSession session) {
        Object userId = session.getAttribute("userId");
        Object roleValue = session.getAttribute("userRole");

        return userId instanceof Number
                && "super_admin".equalsIgnoreCase(String.valueOf(roleValue));
    }

    private long currentUserId(HttpSession session) {
        Object userId = session.getAttribute("userId");

        if (!(userId instanceof Number number)) {
            throw new IllegalStateException(
                    "Your administrator session has expired. Sign in again."
            );
        }

        return number.longValue();
    }
}