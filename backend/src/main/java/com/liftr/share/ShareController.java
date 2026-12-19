package com.liftr.share;

import com.liftr.common.exception.NotFoundException;
import com.liftr.common.security.AuthUser;
import com.liftr.common.web.ClientZone;
import com.liftr.share.ShareDtos.CreateShareRequest;
import com.liftr.share.ShareDtos.MyShare;
import com.liftr.share.ShareDtos.PublicShare;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.ZoneId;
import java.util.List;

@Tag(name = "Share progress")
@RestController
public class ShareController {

    private final ShareService shareService;
    private final ShareCardRenderer renderer;
    private final SharePage sharePage;
    private final String baseUrl;

    public ShareController(ShareService shareService, ShareCardRenderer renderer, SharePage sharePage,
                           @Value("${app.base-url}") String baseUrl) {
        this.shareService = shareService;
        this.renderer = renderer;
        this.sharePage = sharePage;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    @PostMapping("/api/shares")
    @ResponseStatus(HttpStatus.CREATED)
    public MyShare create(@AuthenticationPrincipal AuthUser user, @ClientZone ZoneId zone,
                          @RequestBody(required = false) CreateShareRequest request) {
        boolean showName = request == null || request.showName();
        return MyShare.of(shareService.create(user.id(), showName, zone), baseUrl);
    }

    @GetMapping("/api/shares/mine")
    public List<MyShare> mine(@AuthenticationPrincipal AuthUser user) {
        return shareService.mine(user.id()).stream().map(c -> MyShare.of(c, baseUrl)).toList();
    }

    @DeleteMapping("/api/shares/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        shareService.delete(user.id(), id);
    }

    @GetMapping("/api/public/shares/{slug}")
    public PublicShare view(@PathVariable String slug) {
        return PublicShare.of(shareService.view(slug));
    }

    /** The card picture. A card never changes, so browsers and apps may cache it for a day. */
    @GetMapping(value = "/api/public/shares/{slug}/image.png", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> image(@PathVariable String slug) {
        ShareCard card = shareService.find(slug).orElseThrow(() -> new NotFoundException("Share not found"));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                .contentType(MediaType.IMAGE_PNG)
                .body(renderer.png(card));
    }

    /**
     * The share link itself. Link previews (WhatsApp, Discord, Reddit...) don't run
     * JavaScript, so the page's preview tags are filled in here, then React takes over.
     */
    @GetMapping(value = "/s/{slug}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> page(@PathVariable String slug) {
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .cacheControl(CacheControl.noCache())
                .body(sharePage.html(shareService.find(slug).orElse(null), slug, baseUrl));
    }
}
