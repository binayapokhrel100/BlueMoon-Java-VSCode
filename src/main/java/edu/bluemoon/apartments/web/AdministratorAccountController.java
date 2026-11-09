package edu.bluemoon.apartments.web;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdministratorAccountController {

    @GetMapping("/administrator/account")
    public String account(HttpSession session, Model model) {
        Object userId = session.getAttribute("userId");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number)) {
            return "redirect:/admin/login";
        }

        if (!"admin".equalsIgnoreCase(String.valueOf(userRole))) {
            return "redirect:/";
        }

        model.addAttribute("userName", session.getAttribute("userName"));
        model.addAttribute("userEmail", session.getAttribute("userEmail"));
        model.addAttribute("userRole", "Administrator");
        model.addAttribute("userId", userId);

        return "administrator-account";
    }
}