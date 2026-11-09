package edu.bluemoon.apartments.web;

import edu.bluemoon.apartments.data.CommunityNewsImage;
import edu.bluemoon.apartments.data.CommunityNewsRecord;
import edu.bluemoon.apartments.service.CommunityNewsManagementService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/resident/community-news")
public class ResidentCommunityNewsImageController {

    private final CommunityNewsManagementService communityNewsService;

    public ResidentCommunityNewsImageController(
            CommunityNewsManagementService communityNewsService) {
        this.communityNewsService = communityNewsService;
    }

    @GetMapping("/{newsId}/image")
    public ResponseEntity<byte[]> getNewsImage(
            @PathVariable long newsId,
            HttpSession session) {

        Object userId = session.getAttribute("userId");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number)
                || !"resident".equalsIgnoreCase(String.valueOf(userRole))) {
            return ResponseEntity.status(401).build();
        }

        try {
            CommunityNewsRecord news = communityNewsService.findNews(newsId);

            if (!news.active()) {
                return ResponseEntity.notFound().build();
            }

            CommunityNewsImage image = communityNewsService.findImage(newsId)
                    .orElse(null);

            if (image == null) {
                return ResponseEntity.notFound().build();
            }

            MediaType mediaType = MediaType.parseMediaType(image.contentType());

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_TYPE, mediaType.toString())
                    .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
                    .body(image.data());

        } catch (IllegalArgumentException exception) {
            return ResponseEntity.notFound().build();
        }
    }
}