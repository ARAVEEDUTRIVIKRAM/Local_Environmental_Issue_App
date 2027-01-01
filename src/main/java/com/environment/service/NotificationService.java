package com.environment.service;
import com.environment.model.Notification;
import com.environment.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;
@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository repo;
    @Transactional
    public Notification create(Long userId, String message) {
        return repo.save(Notification.builder().userId(userId).message(message)
                .createdAt(Instant.now()).readFlag(false).build());
    }
    @Transactional(readOnly = true)
    public List<Notification> forUser(Long userId) {
        return repo.findTop50ByUserIdOrderByCreatedAtDescIdDesc(userId);
    }
    @Transactional
    public void markRead(Long id, Long userId) {
        Notification n = repo.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        n.setReadFlag(true);
    }
}
