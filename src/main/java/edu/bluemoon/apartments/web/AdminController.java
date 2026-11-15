package edu.bluemoon.apartments.web;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import edu.bluemoon.apartments.data.AdminMaintenanceRequest;
import edu.bluemoon.apartments.data.AdminResident;
import edu.bluemoon.apartments.data.Apartment;
import edu.bluemoon.apartments.data.ApartmentInspectionRecord;
import edu.bluemoon.apartments.data.ResidentEditRecord;
import edu.bluemoon.apartments.data.TenantHistoryEvent;
import edu.bluemoon.apartments.data.TenantHistoryResident;
import edu.bluemoon.apartments.service.AdminService;
import edu.bluemoon.apartments.service.TenantArchiveService;
import edu.bluemoon.apartments.service.TenantHistoryService;
import jakarta.servlet.http.HttpSession;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AdminController {
        private final AdminService adminService;
        private final TenantArchiveService tenantArchiveService;
        private final TenantHistoryService tenantHistoryService;

        public AdminController(
                        AdminService adminService,
                        TenantArchiveService tenantArchiveService,
                        TenantHistoryService tenantHistoryService) {
                this.adminService = adminService;
                this.tenantArchiveService = tenantArchiveService;
                this.tenantHistoryService = tenantHistoryService;
        }

        @GetMapping("/admin")
        public String dashboard(HttpSession session, Model model) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                List<AdminResident> residents = adminService.residents();
                List<Apartment> apartments = adminService.apartments();
                List<AdminMaintenanceRequest> maintenanceRequests = adminService.maintenanceRequests();

                long occupiedUnits = apartments.stream()
                                .filter(Apartment::occupied)
                                .count();

                long vacantUnits = apartments.size() - occupiedUnits;

                long activeResidents = residents.stream()
                                .filter(AdminResident::isActive)
                                .count();

                long openMaintenance = maintenanceRequests.stream()
                                .filter(request -> {
                                        String status = request.getStatus();
                                        return status == null
                                                        || !(status.equalsIgnoreCase("completed")
                                                                        || status.equalsIgnoreCase("cancelled")
                                                                        || status.equalsIgnoreCase("closed"));
                                })
                                .count();

                Map<String, Long> maintenanceByStatus = maintenanceRequests.stream()
                                .collect(Collectors.groupingBy(
                                                request -> request.getStatus() == null
                                                                ? "Unknown"
                                                                : request.getStatus(),
                                                TreeMap::new,
                                                Collectors.counting()));

                int occupancyPercent = apartments.isEmpty()
                                ? 0
                                : (int) Math.round(occupiedUnits * 100.0 / apartments.size());

                long largestMaintenanceStatusCount = maintenanceByStatus.values().stream()
                                .mapToLong(Long::longValue)
                                .max()
                                .orElse(1);

                model.addAttribute("adminName", session.getAttribute("userName"));
                model.addAttribute("residents", residents);
                model.addAttribute("apartments", apartments);
                model.addAttribute("maintenanceRequests", maintenanceRequests);
                model.addAttribute("totalApartments", apartments.size());
                model.addAttribute("occupiedUnits", occupiedUnits);
                model.addAttribute("vacantUnits", vacantUnits);
                model.addAttribute("activeResidents", activeResidents);
                model.addAttribute("openMaintenance", openMaintenance);
                model.addAttribute("occupancyPercent", occupancyPercent);
                model.addAttribute("maintenanceByStatus", maintenanceByStatus);
                model.addAttribute(
                                "largestMaintenanceStatusCount",
                                largestMaintenanceStatusCount);

                return "admin-dashboard";
        }

        @GetMapping("/admin/tenants")
        public String tenantManagement(HttpSession session, Model model) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                var residents = adminService.residents();
                var apartments = adminService.apartments();

                long activeResidents = residents.stream()
                                .filter(AdminResident::isActive)
                                .count();

                model.addAttribute("adminName", session.getAttribute("userName"));
                model.addAttribute("residents", residents);
                model.addAttribute("apartments", apartments);
                model.addAttribute("residentAccounts", residents.size());
                model.addAttribute("activeResidents", activeResidents);
                model.addAttribute(
                                "residentsWithActiveLease",
                                adminService.activeLeasesForRenewal().size());

                return "admin-tenants";
        }

        @GetMapping("/admin/tenants/add")
        public String showAddResident(HttpSession session, Model model) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                var availableApartments = adminService.apartments().stream()
                                .filter(apartment -> !apartment.occupied()
                                                && adminService.isApartmentClearedForOccupancy(
                                                                apartment.id()))
                                .toList();

                LocalDate today = LocalDate.now();

                model.addAttribute("adminName", session.getAttribute("userName"));
                model.addAttribute("apartments", availableApartments);
                model.addAttribute("defaultLeaseStart", today);
                model.addAttribute("defaultLeaseEnd", today.plusYears(1));

                return "admin-add-resident";
        }

        @PostMapping("/admin/residents")
        public String addResident(
                        HttpSession session,
                        @ModelAttribute ResidentRegistrationForm form,
                        RedirectAttributes redirectAttributes) {

                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                Object sessionUserId = session.getAttribute("userId");
                if (!(sessionUserId instanceof Number adminId)) {
                        return "redirect:/login";
                }

                try {
                        String activationCode = adminService.addResident(
                                        form,
                                        adminId.longValue());

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "Resident account created. Give the resident this one-time activation code through a verified channel.");
                        redirectAttributes.addFlashAttribute(
                                        "activationCode",
                                        activationCode);

                        return "redirect:/admin/tenants";

                } catch (DataIntegrityViolationException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        "Could not create the resident. Check that the email is new and the apartment is available.");

                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/tenants/add";
        }

        @GetMapping("/admin/tenants/{residentId}/edit")
        public String showEditResident(
                        @PathVariable long residentId,
                        HttpSession session,
                        Model model) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                ResidentEditRecord resident;

                try {
                        resident = adminService.residentForEdit(residentId);
                } catch (IllegalArgumentException exception) {
                        return "redirect:/admin/tenants";
                }

                if (!model.containsAttribute("editForm")) {
                        ResidentEditForm form = new ResidentEditForm();
                        form.setFirstName(resident.firstName());
                        form.setLastName(resident.lastName());
                        form.setEmail(resident.email());
                        form.setPhone(resident.phone());
                        form.setActive(resident.active());
                        form.setApartmentId(resident.apartmentId());
                        form.setLeaseStartDate(LocalDate.now());
                        form.setLeaseEndDate(LocalDate.now().plusYears(1));
                        form.setSecurityDeposit(java.math.BigDecimal.ZERO);

                        model.addAttribute("editForm", form);
                }

                var apartments = adminService.apartments().stream()
                                .filter(apartment -> {
                                        boolean isResidentCurrentApartment = resident.apartmentId() != null
                                                        && apartment.id() == resident.apartmentId();

                                        return isResidentCurrentApartment
                                                        || (!apartment.occupied()
                                                                        && adminService.isApartmentClearedForOccupancy(
                                                                                        apartment.id()));
                                })
                                .toList();

                model.addAttribute("adminName", session.getAttribute("userName"));
                model.addAttribute("resident", resident);
                model.addAttribute("apartments", apartments);

                return "admin-edit-resident";
        }

        @PostMapping("/admin/tenants/{residentId}/edit")
        public String updateResident(
                        @PathVariable long residentId,
                        @ModelAttribute("editForm") ResidentEditForm form,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                try {
                        adminService.updateResident(residentId, form);

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "Resident information updated successfully.");

                        return "redirect:/admin/tenants";

                } catch (DataIntegrityViolationException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        "Could not save the changes. Check that the email is not already used.");

                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                redirectAttributes.addFlashAttribute("editForm", form);
                return "redirect:/admin/tenants/" + residentId + "/edit";
        }

        @GetMapping("/admin/tenants/move-out")
        public String showMoveOut(HttpSession session, Model model) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                var residents = adminService.residents();
                var activeLeases = adminService.activeLeasesForMoveOut();

                long activeResidents = residents.stream()
                                .filter(AdminResident::isActive)
                                .count();

                model.addAttribute("adminName", session.getAttribute("userName"));
                model.addAttribute("residentAccounts", residents.size());
                model.addAttribute("activeResidents", activeResidents);
                model.addAttribute("activeLeases", activeLeases);

                return "admin-lease-moveout";
        }

        @PostMapping("/admin/tenants/move-out")
        public String completeMoveOut(
                        HttpSession session,
                        @RequestParam long leaseId,
                        @RequestParam String reason,
                        @RequestParam(defaultValue = "false") boolean confirmMoveOut,
                        RedirectAttributes redirectAttributes) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                Object sessionUserId = session.getAttribute("userId");

                if (!(sessionUserId instanceof Number adminId)) {
                        return "redirect:/login";
                }

                try {
                        adminService.completeMoveOut(
                                        leaseId,
                                        adminId.longValue(),
                                        reason,
                                        confirmMoveOut);

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "The lease was terminated, the resident account was deactivated, and the apartment is awaiting inspection.");

                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/tenants/move-out";
        }

        @GetMapping("/admin/tenants/renewal")
        public String showLeaseRenewal(HttpSession session, Model model) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                var residents = adminService.residents();
                var activeLeases = adminService.activeLeasesForRenewal();

                long activeResidents = residents.stream()
                                .filter(AdminResident::isActive)
                                .count();

                model.addAttribute("adminName", session.getAttribute("userName"));
                model.addAttribute("residentAccounts", residents.size());
                model.addAttribute("activeResidents", activeResidents);
                model.addAttribute("residentsWithActiveLease", activeLeases.size());
                model.addAttribute("activeLeases", activeLeases);
                model.addAttribute("renewalHistory", adminService.leaseRenewalHistory());

                return "admin-lease-renewal";
        }

        @PostMapping("/admin/tenants/renewal")
        public String renewLease(
                        HttpSession session,
                        @RequestParam long leaseId,
                        @RequestParam LocalDate newEndDate,
                        @RequestParam String renewalNotes,
                        @RequestParam(required = false) String confirmed,
                        RedirectAttributes redirectAttributes) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                if (!"yes".equals(confirmed)) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        "Confirm that the renewal has been agreed to before submitting.");
                        return "redirect:/admin/tenants/renewal";
                }

                Object sessionUserId = session.getAttribute("userId");
                Long adminId = sessionUserId instanceof Number number
                                ? number.longValue()
                                : null;

                try {
                        adminService.renewLease(
                                        leaseId,
                                        newEndDate,
                                        renewalNotes,
                                        adminId);

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "The lease renewal was recorded successfully.");

                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/tenants/renewal";
        }

        @GetMapping("/admin/tenants/archive")
        public String showArchiveTenant(HttpSession session, Model model) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                var residents = adminService.residents();
                var activeLeases = adminService.activeLeasesForMoveOut();

                long activeResidents = residents.stream()
                                .filter(AdminResident::isActive)
                                .count();

                model.addAttribute("adminName", session.getAttribute("userName"));
                model.addAttribute("recentArchives", tenantArchiveService.recentArchives());
                model.addAttribute("residentAccounts", residents.size());
                model.addAttribute("activeResidents", activeResidents);
                model.addAttribute("residentsWithActiveLease", activeLeases.size());
                model.addAttribute(
                                "archiveCandidates",
                                tenantArchiveService.eligibleResidents());

                return "admin-archive-tenant";
        }

        @PostMapping("/admin/tenants/archive")
        public String archiveTenant(
                        HttpSession session,
                        @RequestParam long residentId,
                        @RequestParam String reason,
                        @RequestParam(defaultValue = "false") boolean confirmArchive,
                        RedirectAttributes redirectAttributes) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                Object sessionUserId = session.getAttribute("userId");

                if (!(sessionUserId instanceof Number adminId)) {
                        return "redirect:/login";
                }

                try {
                        tenantArchiveService.archiveResident(
                                        residentId,
                                        adminId.longValue(),
                                        reason,
                                        confirmArchive);

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "The resident was archived. Their login was disabled and their apartment was released.");

                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/tenants/archive";
        }

        @GetMapping("/admin/tenants/transfer")
        public String showApartmentTransfer(HttpSession session, Model model) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                var residents = adminService.residents();
                var transferCandidates = adminService.apartmentTransferCandidates();
                var availableApartments = adminService.apartments().stream()
                                .filter(apartment -> !apartment.occupied()
                                                && adminService.isApartmentClearedForOccupancy(
                                                                apartment.id()))
                                .toList();

                long activeResidents = residents.stream()
                                .filter(AdminResident::isActive)
                                .count();

                model.addAttribute("adminName", session.getAttribute("userName"));
                model.addAttribute("residentAccounts", residents.size());
                model.addAttribute("activeResidents", activeResidents);
                model.addAttribute("residentsWithActiveLease", transferCandidates.size());
                model.addAttribute("transferCandidates", transferCandidates);
                model.addAttribute("availableApartments", availableApartments);
                model.addAttribute(
                                "transferHistory",
                                adminService.apartmentTransferHistory());

                return "admin-apartment-transfer";
        }

        @PostMapping("/admin/tenants/transfer")
        public String transferApartment(
                        HttpSession session,
                        @RequestParam long leaseId,
                        @RequestParam long destinationApartmentId,
                        @RequestParam String reason,
                        @RequestParam(defaultValue = "false") boolean confirmTransfer,
                        RedirectAttributes redirectAttributes) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                Object sessionUserId = session.getAttribute("userId");

                if (!(sessionUserId instanceof Number adminId)) {
                        return "redirect:/login";
                }

                try {
                        adminService.transferApartment(
                                        leaseId,
                                        destinationApartmentId,
                                        adminId.longValue(),
                                        reason,
                                        confirmTransfer);

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "The resident was transferred successfully. Their rent, deposit, and lease expiration were carried forward.");

                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/tenants/transfer";
        }

        @GetMapping("/admin/tenants/inspection")
        public String showMoveOutInspection(HttpSession session, Model model) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                var inspections = adminService.apartmentInspections();
                var inspectionQueue = inspections.stream()
                                .filter(record -> !"approved".equalsIgnoreCase(record.status()))
                                .toList();
                var approvedInspections = inspections.stream()
                                .filter(record -> "approved".equalsIgnoreCase(record.status()))
                                .toList();
                var residents = adminService.residents();

                long activeResidents = residents.stream()
                                .filter(AdminResident::isActive)
                                .count();

                long awaitingInspection = inspections.stream()
                                .filter(record -> "awaiting_inspection".equalsIgnoreCase(record.status()))
                                .count();

                long awaitingApproval = inspections.stream()
                                .filter(record -> "awaiting_approval".equalsIgnoreCase(record.status()))
                                .count();

                long totalOnHold = inspections.stream()
                                .filter(record -> "on_hold".equalsIgnoreCase(record.status()))
                                .count();

                model.addAttribute("adminName", session.getAttribute("userName"));
                model.addAttribute("residentAccounts", residents.size());
                model.addAttribute("activeResidents", activeResidents);
                model.addAttribute(
                                "residentsWithActiveLease",
                                adminService.activeLeasesForMoveOut().size());
                model.addAttribute("inspectionHistory", inspections);
                model.addAttribute("inspectionQueue", inspectionQueue);
                model.addAttribute("approvedInspections", approvedInspections);
                model.addAttribute("awaitingInspection", awaitingInspection);
                model.addAttribute("awaitingApproval", awaitingApproval);
                model.addAttribute("totalOnHold", totalOnHold);

                return "admin-move-out-inspection";
        }

        @PostMapping("/admin/tenants/inspection/{inspectionId}/submit")
        public String submitInspection(
                        @PathVariable long inspectionId,
                        @RequestParam String inspectionNotes,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                Object sessionUserId = session.getAttribute("userId");

                if (!(sessionUserId instanceof Number adminId)) {
                        return "redirect:/login";
                }

                try {
                        adminService.submitApartmentInspection(
                                        inspectionId,
                                        inspectionNotes,
                                        adminId.longValue());

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "Inspection submitted and is awaiting approval.");

                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/tenants/inspection";
        }

        @PostMapping("/admin/tenants/inspection/{inspectionId}/approve")
        public String approveInspection(
                        @PathVariable long inspectionId,
                        @RequestParam String resolutionNotes,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                Object sessionUserId = session.getAttribute("userId");

                if (!(sessionUserId instanceof Number adminId)) {
                        return "redirect:/login";
                }

                try {
                        adminService.approveApartmentInspection(
                                        inspectionId,
                                        resolutionNotes,
                                        adminId.longValue());

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "Inspection approved. The apartment is now cleared for assignment.");

                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/tenants/inspection";
        }

        @PostMapping("/admin/tenants/inspection/{inspectionId}/resume")
        public String resumeInspection(
                        @PathVariable long inspectionId,
                        @RequestParam String repairNotes,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                try {
                        adminService.resumeApartmentInspection(
                                        inspectionId,
                                        repairNotes);

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "The inspection has resumed and is awaiting a fresh inspection.");
                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/tenants/inspection";
        }

        @PostMapping("/admin/tenants/inspection/{inspectionId}/hold")
        public String holdInspection(
                        @PathVariable long inspectionId,
                        @RequestParam String reason,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                Object sessionUserId = session.getAttribute("userId");

                if (!(sessionUserId instanceof Number adminId)) {
                        return "redirect:/login";
                }

                try {
                        adminService.holdApartmentInspection(
                                        inspectionId,
                                        reason,
                                        adminId.longValue());

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "The inspection was placed on hold.");

                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/tenants/inspection";
        }

        @GetMapping("/admin/tenants/deposit-settlement")
        public String showDepositSettlements(HttpSession session, Model model) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                var residents = adminService.residents();
                var settlements = adminService.depositSettlements();

                long activeResidents = residents.stream()
                                .filter(AdminResident::isActive)
                                .count();

                long draftCount = settlements.stream()
                                .filter(settlement -> "draft".equalsIgnoreCase(settlement.status()))
                                .count();

                long approvedCount = settlements.stream()
                                .filter(settlement -> "approved".equalsIgnoreCase(settlement.status()))
                                .count();

                long refundedCount = settlements.stream()
                                .filter(settlement -> "refunded".equalsIgnoreCase(settlement.status()))
                                .count();

                model.addAttribute("adminName", session.getAttribute("userName"));
                model.addAttribute("residents", residents);
                model.addAttribute("residentAccounts", residents.size());
                model.addAttribute("activeResidents", activeResidents);
                model.addAttribute(
                                "residentsWithActiveLease",
                                adminService.activeLeasesForRenewal().size());
                model.addAttribute(
                                "eligibleDepositSettlements",
                                adminService.eligibleDepositSettlements());
                model.addAttribute("depositSettlements", settlements);
                model.addAttribute("draftSettlementCount", draftCount);
                model.addAttribute("approvedSettlementCount", approvedCount);
                model.addAttribute("refundedSettlementCount", refundedCount);

                return "admin-deposit-settlement";
        }

        @PostMapping("/admin/tenants/deposit-settlement")
        public String createDepositSettlement(
                        HttpSession session,
                        @RequestParam long leaseId,
                        RedirectAttributes redirectAttributes) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                Object sessionUserId = session.getAttribute("userId");

                if (!(sessionUserId instanceof Number adminId)) {
                        return "redirect:/login";
                }

                try {
                        adminService.createDepositSettlementDraft(
                                        leaseId,
                                        adminId.longValue());

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "Settlement draft created. Review the deductions and refund amount.");
                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/tenants/deposit-settlement";
        }

        @PostMapping("/admin/tenants/deposit-settlement/{settlementId}/draft")
        public String updateDepositSettlementDraft(
                        @PathVariable long settlementId,
                        @RequestParam BigDecimal deductionsAmount,
                        @RequestParam(required = false) String deductionNotes,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                try {
                        adminService.updateDepositSettlementDraft(
                                        settlementId,
                                        deductionsAmount,
                                        deductionNotes);

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "Settlement draft updated. The refund and amount due have been recalculated.");
                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/tenants/deposit-settlement";
        }

        @PostMapping("/admin/tenants/deposit-settlement/{settlementId}/approve")
        public String approveDepositSettlement(
                        @PathVariable long settlementId,
                        @RequestParam(defaultValue = "false") boolean confirmed,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                Object sessionUserId = session.getAttribute("userId");

                if (!(sessionUserId instanceof Number adminId)) {
                        return "redirect:/login";
                }

                try {
                        adminService.approveDepositSettlement(
                                        settlementId,
                                        adminId.longValue(),
                                        confirmed);

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "Settlement approved. No refund payment was sent.");
                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/tenants/deposit-settlement";
        }

        @PostMapping("/admin/tenants/deposit-settlement/{settlementId}/refund")
        public String recordDepositRefund(
                        @PathVariable long settlementId,
                        @RequestParam String refundReference,
                        @RequestParam(defaultValue = "false") boolean confirmed,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                Object sessionUserId = session.getAttribute("userId");

                if (!(sessionUserId instanceof Number adminId)) {
                        return "redirect:/login";
                }

                try {
                        adminService.recordDepositRefund(
                                        settlementId,
                                        refundReference,
                                        adminId.longValue(),
                                        confirmed);

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "The externally paid refund was recorded.");
                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/tenants/deposit-settlement";
        }

        @GetMapping("/admin/tenants/history")
        public String showTenantHistory(
                        @RequestParam(required = false) Long residentId,
                        @RequestParam(required = false, defaultValue = "all") String category,
                        @RequestParam(required = false, defaultValue = "") String search,
                        HttpSession session,
                        Model model) {
                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                var residents = tenantHistoryService.residents();
                long activeResidents = residents.stream()
                                .filter(TenantHistoryResident::active)
                                .count();

                Long selectedResidentId = residentId;
                if (selectedResidentId == null && !residents.isEmpty()) {
                        selectedResidentId = residents.get(0).id();
                }

                var selectedResident = selectedResidentId == null
                                ? null
                                : tenantHistoryService.resident(selectedResidentId).orElse(null);

                List<TenantHistoryEvent> allEvents = selectedResident == null
                                ? List.of()
                                : tenantHistoryService.events(selectedResident.id());

                List<TenantHistoryEvent> filteredEvents = tenantHistoryService.filterEvents(
                                allEvents,
                                category,
                                search);

                model.addAttribute("adminName", session.getAttribute("userName"));
                model.addAttribute("historyResidents", residents);
                model.addAttribute("selectedResident", selectedResident);
                model.addAttribute(
                                "selectedResidentId",
                                selectedResident == null ? null : selectedResident.id());
                model.addAttribute("eventCategories", tenantHistoryService.categories(allEvents));
                model.addAttribute("historyEvents", filteredEvents);
                model.addAttribute("allHistoryEvents", allEvents);
                model.addAttribute("eventCategory", category);
                model.addAttribute("searchActivity", search);
                model.addAttribute("matchingEventCount", filteredEvents.size());
                model.addAttribute("totalEventCount", allEvents.size());

                model.addAttribute("residentAccounts", residents.size());
                model.addAttribute("activeResidents", activeResidents);
                model.addAttribute(
                                "residentsWithActiveLease",
                                adminService.activeLeasesForRenewal().size());
                model.addAttribute(
                                "leaseCount",
                                tenantHistoryService.countCategory(allEvents, "Lease"));
                model.addAttribute(
                                "transferCount",
                                tenantHistoryService.countCategory(allEvents, "Transfer"));
                model.addAttribute(
                                "rentPaymentCount",
                                tenantHistoryService.countCategory(allEvents, "Rent Payment"));
                model.addAttribute(
                                "maintenanceCount",
                                tenantHistoryService.countCategory(allEvents, "Maintenance"));
                model.addAttribute(
                                "inspectionCount",
                                tenantHistoryService.countCategory(allEvents, "Move-Out Inspection"));
                model.addAttribute(
                                "settlementCount",
                                tenantHistoryService.countCategory(
                                                allEvents,
                                                "Security Deposit Settlement"));
                model.addAttribute(
                                "confirmedPaymentsTotal",
                                tenantHistoryService.confirmedPaymentsTotal(allEvents));

                return "admin-tenant-history";
        }

        @GetMapping("/admin/tenants/history/export.csv")
        public ResponseEntity<byte[]> exportTenantHistoryCsv(
                        @RequestParam long residentId,
                        @RequestParam(required = false, defaultValue = "all") String category,
                        @RequestParam(required = false, defaultValue = "") String search,
                        HttpSession session) {
                if (!isAdmin(session)) {
                        return ResponseEntity.status(403).build();
                }

                if (tenantHistoryService.resident(residentId).isEmpty()) {
                        return ResponseEntity.notFound().build();
                }

                List<TenantHistoryEvent> events = tenantHistoryService.filterEvents(
                                tenantHistoryService.events(residentId),
                                category,
                                search);

                StringBuilder csv = new StringBuilder("\uFEFF");
                csv.append("Date,Category,Event,Details,Amount\r\n");
                for (TenantHistoryEvent event : events) {
                        csv.append(csvCell(event.eventAt() == null
                                        ? ""
                                        : DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(event.eventAt())))
                                        .append(',')
                                        .append(csvCell(event.category()))
                                        .append(',')
                                        .append(csvCell(event.eventName()))
                                        .append(',')
                                        .append(csvCell(event.details()))
                                        .append(',')
                                        .append(csvCell(event.amount() == null
                                                        ? ""
                                                        : event.amount().toPlainString()))
                                        .append("\r\n");
                }

                return ResponseEntity.ok()
                                .cacheControl(CacheControl.noStore())
                                .header(
                                                HttpHeaders.CONTENT_DISPOSITION,
                                                "attachment; filename=\"tenant-history-" + residentId + ".csv\"")
                                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
        }

        @GetMapping("/admin/tenants/history/export.zip")
        public ResponseEntity<byte[]> exportCompleteTenantHistoryZip(
                        @RequestParam long residentId,
                        HttpSession session) {
                if (!isAdmin(session)) {
                        return ResponseEntity.status(403).build();
                }

                var resident = tenantHistoryService.resident(residentId).orElse(null);
                if (resident == null) {
                        return ResponseEntity.notFound().build();
                }

                List<TenantHistoryEvent> events = tenantHistoryService.events(residentId);
                StringBuilder profileCsv = new StringBuilder("\uFEFF");
                profileCsv.append(
                                "Resident ID,First Name,Last Name,Email,Phone,Current Apartment,"
                                                + "Account Status,Account Created\r\n");
                profileCsv.append(csvCell(String.valueOf(resident.id()))).append(',')
                                .append(csvCell(resident.firstName())).append(',')
                                .append(csvCell(resident.lastName())).append(',')
                                .append(csvCell(resident.email())).append(',')
                                .append(csvCell(resident.phone())).append(',')
                                .append(csvCell(resident.unitNumber())).append(',')
                                .append(csvCell(resident.active() ? "Active" : "Archived"))
                                .append(',')
                                .append(csvCell(resident.createdAt() == null
                                                ? ""
                                                : DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(resident.createdAt())))
                                .append("\r\n");

                StringBuilder activityCsv = new StringBuilder("\uFEFF");
                activityCsv.append("Date,Category,Event,Details,Amount\r\n");
                for (TenantHistoryEvent event : events) {
                        activityCsv.append(csvCell(event.eventAt() == null
                                        ? ""
                                        : DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(event.eventAt())))
                                        .append(',')
                                        .append(csvCell(event.category()))
                                        .append(',')
                                        .append(csvCell(event.eventName()))
                                        .append(',')
                                        .append(csvCell(event.details()))
                                        .append(',')
                                        .append(csvCell(event.amount() == null
                                                        ? ""
                                                        : event.amount().toPlainString()))
                                        .append("\r\n");
                }

                try {
                        ByteArrayOutputStream output = new ByteArrayOutputStream();
                        try (ZipOutputStream zip = new ZipOutputStream(output, StandardCharsets.UTF_8)) {
                                addZipEntry(zip, "resident-profile.csv", profileCsv.toString());
                                addZipEntry(zip, "activity-timeline.csv", activityCsv.toString());
                        }

                        return ResponseEntity.ok()
                                        .cacheControl(CacheControl.noStore())
                                        .header(
                                                        HttpHeaders.CONTENT_DISPOSITION,
                                                        "attachment; filename=\"tenant-history-" + residentId
                                                                        + ".zip\"")
                                        .contentType(MediaType.parseMediaType("application/zip"))
                                        .body(output.toByteArray());
                } catch (IOException exception) {
                        throw new IllegalStateException(
                                        "The tenant history archive could not be created.",
                                        exception);
                }
        }

        private static void addZipEntry(
                        ZipOutputStream zip,
                        String entryName,
                        String content) throws IOException {
                zip.putNextEntry(new ZipEntry(entryName));
                zip.write(content.getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
        }

        private static String csvCell(String value) {
                if (value == null) {
                        value = "";
                }

                String trimmed = value.stripLeading();
                if (!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0) {
                        value = "'" + value;
                }

                return "\"" + value.replace("\"", "\"\"") + "\"";
        }

        @GetMapping("/admin/apartments")
        public String apartmentManagement(
                        @RequestParam(defaultValue = "availability") String workflow,
                        @RequestParam(defaultValue = "") String search,
                        @RequestParam(defaultValue = "all") String availability,
                        @RequestParam(required = false) Long apartmentId,
                        HttpSession session,
                        Model model) {

                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                List<Apartment> allApartments = adminService.apartments();
                List<AdminResident> allResidents = adminService.residents();
                List<ApartmentInspectionRecord> inspectionRecords = adminService.apartmentInspections();

                Map<String, List<AdminResident>> activeResidentsByUnit = allResidents.stream()
                                .filter(AdminResident::isActive)
                                .filter(resident -> resident.getUnitNumber() != null)
                                .collect(Collectors.groupingBy(AdminResident::getUnitNumber));

                Map<Long, String> apartmentAvailability = allApartments.stream()
                                .collect(Collectors.toMap(
                                                Apartment::id,
                                                apartment -> {
                                                        if (apartment.occupied()) {
                                                                return "Occupied";
                                                        }

                                                        return adminService.isApartmentClearedForOccupancy(
                                                                        apartment.id())
                                                                                        ? "Vacant — Available"
                                                                                        : "Inspection Hold";
                                                }));

                long totalApartments = allApartments.size();

                long occupiedApartments = allApartments.stream()
                                .filter(Apartment::occupied)
                                .count();

                long availableApartments = allApartments.stream()
                                .filter(apartment -> !apartment.occupied())
                                .filter(apartment -> adminService.isApartmentClearedForOccupancy(apartment.id()))
                                .count();

                long inspectionHolds = inspectionRecords.stream()
                                .filter(inspection -> !"approved".equalsIgnoreCase(inspection.status()))
                                .map(ApartmentInspectionRecord::apartmentId)
                                .distinct()
                                .count();

                long needsReview = inspectionRecords.stream()
                                .filter(inspection -> "awaiting_inspection".equalsIgnoreCase(inspection.status())
                                                || "awaiting_approval".equalsIgnoreCase(inspection.status()))
                                .map(ApartmentInspectionRecord::apartmentId)
                                .distinct()
                                .count();

                long repairsRequired = inspectionRecords.stream()
                                .filter(inspection -> "on_hold".equalsIgnoreCase(inspection.status()))
                                .map(ApartmentInspectionRecord::apartmentId)
                                .distinct()
                                .count();

                String selectedWorkflow = switch (workflow) {
                        case "directory", "add", "edit" -> workflow;
                        default -> "availability";
                };

                String searchText = search == null
                                ? ""
                                : search.trim().toLowerCase(java.util.Locale.ROOT);

                List<Apartment> visibleApartments = allApartments.stream()
                                .filter(apartment -> {
                                        if (searchText.isBlank()) {
                                                return true;
                                        }

                                        boolean unitMatches = apartment.unitNumber() != null
                                                        && apartment.unitNumber()
                                                                        .toLowerCase(java.util.Locale.ROOT)
                                                                        .contains(searchText);

                                        boolean residentMatches = activeResidentsByUnit
                                                        .getOrDefault(apartment.unitNumber(), List.of())
                                                        .stream()
                                                        .anyMatch(resident -> {
                                                                String fullName = resident.getFirstName()
                                                                                + " "
                                                                                + resident.getLastName();

                                                                return fullName.toLowerCase(
                                                                                java.util.Locale.ROOT)
                                                                                .contains(searchText);
                                                        });

                                        return unitMatches || residentMatches;
                                })
                                .filter(apartment -> {
                                        boolean cleared = adminService
                                                        .isApartmentClearedForOccupancy(apartment.id());

                                        if ("occupied".equalsIgnoreCase(availability)) {
                                                return apartment.occupied();
                                        }

                                        if ("available".equalsIgnoreCase(availability)
                                                        || "vacant".equalsIgnoreCase(availability)) {
                                                return !apartment.occupied() && cleared;
                                        }

                                        if ("hold".equalsIgnoreCase(availability)) {
                                                return !cleared;
                                        }

                                        return true;
                                })
                                .toList();

                Apartment selectedApartment = allApartments.stream()
                                .filter(apartment -> apartmentId != null
                                                ? apartment.id() == apartmentId
                                                : !allApartments.isEmpty()
                                                                && apartment.id() == allApartments.get(0).id())
                                .findFirst()
                                .orElse(null);

                model.addAttribute("adminName", session.getAttribute("userName"));
                model.addAttribute("apartments", visibleApartments);
                model.addAttribute("allApartments", allApartments);
                model.addAttribute("residents", allResidents);
                model.addAttribute("activeResidentsByUnit", activeResidentsByUnit);
                model.addAttribute("apartmentAvailability", apartmentAvailability);
                model.addAttribute("selectedApartment", selectedApartment);
                model.addAttribute(
                                "selectedApartmentId",
                                selectedApartment == null ? null : selectedApartment.id());

                model.addAttribute("workflow", selectedWorkflow);
                model.addAttribute("search", search == null ? "" : search);
                model.addAttribute("availability", availability);

                model.addAttribute("totalApartments", totalApartments);
                model.addAttribute("occupiedApartments", occupiedApartments);
                model.addAttribute("availableApartments", availableApartments);
                model.addAttribute("inspectionHolds", inspectionHolds);
                model.addAttribute("needsReview", needsReview);
                model.addAttribute("repairsRequired", repairsRequired);
                model.addAttribute("inspectionRecords", inspectionRecords);

                return "admin-apartments";
        }

        @PostMapping("/admin/apartments/create")
        public String createApartment(
                        @RequestParam String unitNumber,
                        @RequestParam(required = false) Integer floor,
                        @RequestParam int bedrooms,
                        @RequestParam BigDecimal bathrooms,
                        @RequestParam(required = false) Integer squareFeet,
                        @RequestParam BigDecimal monthlyRent,
                        @RequestParam(defaultValue = "false") boolean hasPatio,
                        @RequestParam(defaultValue = "None") String parkingType,
                        @RequestParam(defaultValue = "false") boolean petsAllowed,
                        @RequestParam(defaultValue = "0.00") BigDecimal petDeposit,
                        @RequestParam(defaultValue = "0.00") BigDecimal monthlyPetRent,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {

                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                try {
                        adminService.createApartment(
                                        unitNumber,
                                        floor,
                                        bedrooms,
                                        bathrooms,
                                        squareFeet,
                                        monthlyRent,
                                        hasPatio,
                                        parkingType,
                                        petsAllowed,
                                        petDeposit,
                                        monthlyPetRent);

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "Apartment created successfully.");

                        return "redirect:/admin/apartments?workflow=directory";

                } catch (DataIntegrityViolationException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        "Could not create the apartment. Check that the unit number is not already in use.");

                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/apartments?workflow=add";
        }

        @PostMapping("/admin/tenants/{residentId}/password-reset-code")
        public String generatePasswordResetCode(
                        @PathVariable long residentId,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {

                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                Object sessionUserId = session.getAttribute("userId");
                if (!(sessionUserId instanceof Number adminId)) {
                        return "redirect:/login";
                }

                try {
                        String resetCode = adminService.issuePasswordResetCode(
                                        residentId,
                                        adminId.longValue());

                        redirectAttributes.addFlashAttribute(
                                        "passwordResetCode",
                                        resetCode);
                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "A one-time password reset code was generated. Give it to the verified resident.");

                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/tenants";
        }

        @PostMapping("/admin/apartments/{apartmentId}/update")
        public String updateApartment(
                        @PathVariable long apartmentId,
                        @RequestParam String unitNumber,
                        @RequestParam(required = false) Integer floor,
                        @RequestParam int bedrooms,
                        @RequestParam BigDecimal bathrooms,
                        @RequestParam(required = false) Integer squareFeet,
                        @RequestParam BigDecimal monthlyRent,
                        @RequestParam(defaultValue = "false") boolean hasPatio,
                        @RequestParam(defaultValue = "None") String parkingType,
                        @RequestParam(defaultValue = "false") boolean petsAllowed,
                        @RequestParam(defaultValue = "0.00") BigDecimal petDeposit,
                        @RequestParam(defaultValue = "0.00") BigDecimal monthlyPetRent,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {

                if (!isAdmin(session)) {
                        return "redirect:/login";
                }

                try {
                        adminService.updateApartment(
                                        apartmentId,
                                        unitNumber,
                                        floor,
                                        bedrooms,
                                        bathrooms,
                                        squareFeet,
                                        monthlyRent,
                                        hasPatio,
                                        parkingType,
                                        petsAllowed,
                                        petDeposit,
                                        monthlyPetRent);

                        redirectAttributes.addFlashAttribute(
                                        "successMessage",
                                        "Apartment details updated successfully.");

                } catch (DataIntegrityViolationException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        "Could not save the apartment. Check that the unit number is not already in use.");

                } catch (IllegalArgumentException | IllegalStateException exception) {
                        redirectAttributes.addFlashAttribute(
                                        "errorMessage",
                                        exception.getMessage());
                }

                return "redirect:/admin/apartments?workflow=edit&apartmentId="
                                + apartmentId;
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
