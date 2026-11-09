package edu.bluemoon.apartments.web;

import java.util.List;

import edu.bluemoon.apartments.data.MaintenanceManagementRequest;
import edu.bluemoon.apartments.data.MaintenanceUpdateEntry;
import edu.bluemoon.apartments.service.AdminMaintenanceService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AdminMaintenanceController {
    private final AdminMaintenanceService adminMaintenanceService;

    public AdminMaintenanceController(
            AdminMaintenanceService adminMaintenanceService) {
        this.adminMaintenanceService = adminMaintenanceService;
    }

    @GetMapping("/admin/maintenance")
    public String maintenance(
            HttpSession session,
            Model model,
            @RequestParam(defaultValue = "directory") String tab,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "all") String status,
            @RequestParam(defaultValue = "all") String urgency,
            @RequestParam(required = false) Long requestId) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        String selectedTab = "update".equalsIgnoreCase(tab)
                ? "update"
                : "directory";

        var summary = adminMaintenanceService.summary();
        List<MaintenanceManagementRequest> requests =
                adminMaintenanceService.recentRequests(search, status, urgency);

        MaintenanceManagementRequest selectedRequest = null;
        List<MaintenanceUpdateEntry> requestHistory = List.of();

        if (requestId != null) {
            try {
                selectedRequest =
                        adminMaintenanceService.findRecentRequest(requestId);
                requestHistory =
                        adminMaintenanceService.requestHistory(requestId);
            } catch (IllegalArgumentException ignored) {
                // The page still loads; the request may no longer be available.
            }
        } else if (!requests.isEmpty()) {
            selectedRequest = requests.get(0);
            requestHistory = adminMaintenanceService
                    .requestHistory(selectedRequest.id());
        }

        MaintenanceUpdateForm updateForm = new MaintenanceUpdateForm();

        if (selectedRequest != null) {
            updateForm.setRequestId(selectedRequest.id());
            updateForm.setStatus(selectedRequest.status());
            updateForm.setTechnicianName(selectedRequest.technicianName());
        }

        model.addAttribute("adminName", session.getAttribute("userName"));
        model.addAttribute("summary", summary);
        model.addAttribute("requests", requests);
        model.addAttribute("selectedRequest", selectedRequest);
        model.addAttribute("requestHistory", requestHistory);
        model.addAttribute("maintenanceUpdateForm", updateForm);
        model.addAttribute("tab", selectedTab);
        model.addAttribute("search", search);
        model.addAttribute("status", status);
        model.addAttribute("urgency", urgency);

        return "admin-maintenance";
    }

    @PostMapping("/admin/maintenance/update")
    public String updateRequest(
            HttpSession session,
            @ModelAttribute("maintenanceUpdateForm")
            MaintenanceUpdateForm form,
            RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        try {
            adminMaintenanceService.updateRequest(form);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Maintenance request updated successfully.");
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage());
        }

        String redirect = "redirect:/admin/maintenance?tab=update";

        if (form.getRequestId() != null) {
            redirect += "&requestId=" + form.getRequestId();
        }

        return redirect;
    }

    private boolean isAdmin(HttpSession session) {
        Object userId = session.getAttribute("userId");
        Object userRole = session.getAttribute("userRole");
        String role = String.valueOf(userRole);

        return userId instanceof Number
                && ("admin".equalsIgnoreCase(role)
                || "super_admin".equalsIgnoreCase(role));
    }
}