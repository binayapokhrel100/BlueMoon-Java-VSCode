package edu.bluemoon.apartments.web;

import edu.bluemoon.apartments.data.CommunityNewsImage;
import edu.bluemoon.apartments.data.CommunityNewsRecord;
import edu.bluemoon.apartments.service.CommunityNewsManagementService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/community-news")
public class CommunityNewsManagementController {
    private final CommunityNewsManagementService communityNewsService;

    public CommunityNewsManagementController(
            CommunityNewsManagementService communityNewsService) {
        this.communityNewsService = communityNewsService;
    }

    @GetMapping
    public String showCommunityNews(
            @RequestParam(defaultValue = "directory") String tab,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "all") String visibility,
            @RequestParam(required = false) Long newsId,
            Model model) {

        String activeTab = switch (tab) {
            case "create" -> "create";
            case "edit" -> "edit";
            default -> "directory";
        };

        model.addAttribute("summary", communityNewsService.summary());
        model.addAttribute("newsItems",
                communityNewsService.recentNews(search, visibility));
        model.addAttribute("activeTab", activeTab);
        model.addAttribute("search", search == null ? "" : search);
        model.addAttribute("visibility", visibility);

        CommunityNewsForm form = new CommunityNewsForm();
        CommunityNewsRecord selectedNews = null;

        if ("edit".equals(activeTab) && newsId != null) {
            try {
                selectedNews = communityNewsService.findNews(newsId);
                form.setId(selectedNews.id());
                form.setTitle(selectedNews.title());
                form.setSummary(selectedNews.summary());
                form.setCategory(selectedNews.category());
                form.setSourceName(selectedNews.sourceName());
                form.setSourceUrl(selectedNews.sourceUrl());
                form.setActive(selectedNews.active());
            } catch (IllegalArgumentException exception) {
                model.addAttribute("errorMessage", exception.getMessage());
            }
        }

        model.addAttribute("communityNewsForm", form);
        model.addAttribute("selectedNews", selectedNews);
        model.addAttribute("selectedNewsId",
                selectedNews == null ? null : selectedNews.id());

        return "admin-community-news";
    }

    @PostMapping("/save")
    public String saveCommunityNews(
            @ModelAttribute("communityNewsForm") CommunityNewsForm form,
            RedirectAttributes redirectAttributes) {

        try {
            communityNewsService.saveNews(form);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    form.getId() == null
                            ? "Community news was created."
                            : "Community news changes were saved.");
            return "redirect:/admin/community-news";
        } catch (IllegalArgumentException | IllegalStateException exception) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage());

            String tab = form.getId() == null ? "create" : "edit";
            String redirect = "redirect:/admin/community-news?tab=" + tab;

            if (form.getId() != null) {
                redirect += "&newsId=" + form.getId();
            }

            return redirect;
        }
    }

    @GetMapping("/{newsId}/image")
    public ResponseEntity<byte[]> getNewsImage(@PathVariable long newsId) {
        return communityNewsService.findImage(newsId)
                .map(this::imageResponse)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private ResponseEntity<byte[]> imageResponse(CommunityNewsImage image) {
        MediaType mediaType = MediaType.parseMediaType(image.contentType());

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, mediaType.toString())
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
                .body(image.data());
    }
}