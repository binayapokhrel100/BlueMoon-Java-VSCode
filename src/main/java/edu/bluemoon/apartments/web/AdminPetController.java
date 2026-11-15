package edu.bluemoon.apartments.web;

import edu.bluemoon.apartments.data.ResidentPetDao;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AdminPetController {
    private final ResidentPetDao residentPetDao;

    public AdminPetController(ResidentPetDao residentPetDao) {
        this.residentPetDao = residentPetDao;
    }

    @GetMapping("/admin/tenants/pets")
    public String showPetApplications(HttpSession session, Model model) {
        if (!isAdmin(session)) {
            return "redirect:/admin/login";
        }

        model.addAttribute("petApplications", residentPetDao.findAllForAdmin());
        return "admin-pet-applications";
    }

    @PostMapping("/admin/tenants/pets/{petId}/decision")
    public String decidePetApplication(
            @PathVariable long petId,
            @RequestParam String decision,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (!isAdmin(session)) {
            return "redirect:/admin/login";
        }

        if (!"Approved".equals(decision) && !"Denied".equals(decision)) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Choose a valid approval decision.");
            return "redirect:/admin/tenants/pets";
        }

        int updatedRows =
                residentPetDao.decidePendingApplication(petId, decision);

        if (updatedRows > 0) {
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "The pet application was " + decision.toLowerCase() + ".");
        } else {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "The application could not be updated. It may no longer be pending, "
                            + "or the apartment does not allow pets.");
        }

        return "redirect:/admin/tenants/pets";
    }

    private boolean isAdmin(HttpSession session) {
        Object userId = session.getAttribute("userId");
        Object role = session.getAttribute("userRole");

        if (!(userId instanceof Number) || role == null) {
            return false;
        }

        String roleName = role.toString();
        return "admin".equalsIgnoreCase(roleName)
                || "super_admin".equalsIgnoreCase(roleName);
    }
}