package com.example.dedus.order.photo;

import com.example.dedus.order.RepairOrderService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.exception.SdkException;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders/{orderId}/photos")
public class PhotoController {
    private final RepairOrderService orders;
    private final PhotoStorage storage;

    public PhotoController(RepairOrderService orders, PhotoStorage storage) {
        this.orders = orders;
        this.storage = storage;
    }

    public record Album(boolean enabled, List<UUID> photos) {}

    @GetMapping
    public Album list(@AuthenticationPrincipal Jwt jwt, @PathVariable int orderId) {
        return new Album(storage.enabled(), orders.photos(Long.parseLong(jwt.getSubject()), orderId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> download(@AuthenticationPrincipal Jwt jwt, @PathVariable int orderId,
                                           @PathVariable UUID id) {
        if (!orders.photos(Long.parseLong(jwt.getSubject()), orderId).contains(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_JPEG).body(storage.read(id));
    }

    @PostMapping(consumes = {"image/jpeg", "image/png"})
    @ResponseStatus(HttpStatus.CREATED)
    public UUID upload(@AuthenticationPrincipal Jwt jwt, @PathVariable int orderId,
                       HttpServletRequest request) throws IOException {
        long actorId = Long.parseLong(jwt.getSubject());
        orders.checkPhotoUpload(actorId, orderId);
        if (!storage.enabled()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        UUID id = UUID.randomUUID();
        storage.save(id, DevicePhoto.jpeg(request.getInputStream()));
        try {
            orders.attachPhoto(actorId, orderId, id);
        } catch (RuntimeException error) {
            storage.delete(id);
            throw error;
        }
        return id;
    }

    @ExceptionHandler(SdkException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public void storageUnavailable() {}
}
