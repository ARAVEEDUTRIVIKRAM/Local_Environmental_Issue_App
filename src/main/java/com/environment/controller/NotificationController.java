package com.environment.controller;
import com.environment.model.Notification;
import com.environment.service.CurrentUserService;
import com.environment.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService service;
    private final CurrentUserService currentUser;
    @GetMapping public List<Notification> myNotifications(Authentication auth) {
        return service.forUser(currentUser.idFor(auth.getName()));
    }
    @PutMapping("/{id}/read")
    public ResponseEntity<Void> markRead(@PathVariable Long id, Authentication auth) {
        service.markRead(id, currentUser.idFor(auth.getName()));
        return ResponseEntity.noContent().build();
    }
}
