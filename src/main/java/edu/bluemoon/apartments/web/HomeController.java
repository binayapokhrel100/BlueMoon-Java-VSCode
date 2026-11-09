package edu.bluemoon.apartments.web;

import edu.bluemoon.apartments.service.HomeService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {
    private final HomeService homeService;
    public HomeController(HomeService homeService) { this.homeService = homeService; }
    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("projectName", homeService.projectName());
        model.addAttribute("architecture", "HTML/CSS → Java service → DAO + JDBC → SQL database");
        model.addAttribute("apartments", homeService.apartmentSummary());
        model.addAttribute("apartmentSummary", homeService.apartmentSummary());
        model.addAttribute("apartments", homeService.apartments());
        return "index";
    }
}
