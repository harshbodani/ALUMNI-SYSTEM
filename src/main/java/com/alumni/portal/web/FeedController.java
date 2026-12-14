package com.alumni.portal.web;

import com.alumni.portal.model.*;
import com.alumni.portal.repo.*;
import com.alumni.portal.service.CurrentUser;
import java.io.IOException;
import java.security.Principal;
import java.time.Duration;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class FeedController {
    private final PostRepository posts;
    private final PostImageRepository images;
    private final CurrentUser current;

    public FeedController(PostRepository posts, PostImageRepository images, CurrentUser current) {
        this.posts = posts;
        this.images = images;
        this.current = current;
    }

    @GetMapping("/feed")
    String feed(@RequestParam(required = false) Category category,
                @RequestParam(defaultValue = "0") int page, Model model) {
        var pageable = PageRequest.of(Math.max(page, 0), 20);
        model.addAttribute("posts", category == null
            ? posts.findAllByOrderByCreatedAtDesc(pageable)
            : posts.findByCategoryOrderByCreatedAtDesc(category, pageable));
        model.addAttribute("category", category);
        model.addAttribute("categories", Category.values());
        return "feed";
    }

    @PostMapping("/feed")
    @Transactional
    public String create(@RequestParam String body, @RequestParam Category category,
                         @RequestParam(required = false) MultipartFile image,
                         Principal principal, RedirectAttributes flash) throws IOException {
        String text = body.strip();
        if (text.isEmpty() || text.length() > 2000) {
            flash.addFlashAttribute("error", "A post needs 1 to 2000 characters.");
            return "redirect:/feed";
        }
        byte[] data = image == null || image.isEmpty() ? null : image.getBytes();
        String type = data == null ? null : imageType(data);
        if (data != null && type == null) {
            flash.addFlashAttribute("error", "Only PNG, JPEG or GIF images are allowed.");
            return "redirect:/feed";
        }
        Post post = posts.save(new Post(current.of(principal), category, text, data != null));
        if (data != null) images.save(new PostImage(post.getId(), type, data));
        return "redirect:/feed";
    }

    /** Decides the type from the file's first bytes; the browser's claim is not trusted. */
    static String imageType(byte[] d) {
        if (d.length > 8 && d[0] == (byte) 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G') return "image/png";
        if (d.length > 3 && d[0] == (byte) 0xFF && d[1] == (byte) 0xD8 && d[2] == (byte) 0xFF) return "image/jpeg";
        if (d.length > 6 && d[0] == 'G' && d[1] == 'I' && d[2] == 'F' && d[3] == '8') return "image/gif";
        return null;
    }

    @GetMapping("/feed/{id}/image")
    ResponseEntity<byte[]> image(@PathVariable Long id) {
        PostImage image = images.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(image.getContentType()))
            .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
            .body(image.getData());
    }

    @PostMapping("/feed/{id}/delete")
    String delete(@PathVariable Long id, Principal principal) {
        Post post = posts.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        User me = current.of(principal);
        if (me.getRole() != Role.ADMIN && !post.getAuthor().getId().equals(me.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        posts.delete(post);
        return "redirect:/feed";
    }
}
