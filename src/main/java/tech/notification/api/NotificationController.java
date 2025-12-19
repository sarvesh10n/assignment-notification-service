package tech.notification.api;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tech.notification.api.dto.SendNotificationRequest;
import tech.notification.api.dto.SendNotificationResponse;
import tech.notification.service.NotificationCommandService;

@RestController
@RequestMapping("/notifications")
public class NotificationController {
    private final NotificationCommandService commandService;

    public NotificationController(NotificationCommandService commandService) {
        this.commandService = commandService;
    }

    @PostMapping("/send")
    public ResponseEntity<SendNotificationResponse> send(@Valid @RequestBody SendNotificationRequest request) {
        return ResponseEntity.ok(commandService.createNotification(request));
    }
}