package org.vti.dtn2504.notificationservice.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.vti.dtn2504.common.api.response.ApiResponse;
import org.vti.dtn2504.notificationservice.dto.OrderPlacedEvent;
import org.vti.dtn2504.notificationservice.dto.request.SendNotificationRequest;
import org.vti.dtn2504.notificationservice.dto.response.NotificationResponse;
import org.vti.dtn2504.notificationservice.service.NotificationService;

@RequestMapping(value = "/api/v1/notifications")
@RestController
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;
    @PostMapping("/order-placed")
    public ResponseEntity<ApiResponse<NotificationResponse>> sendOrderPlaced(@RequestBody SendNotificationRequest request) {
        NotificationResponse notificationResponse = notificationService.sendNotification(request);
        return ResponseEntity.ok(ApiResponse.success(notificationResponse));
    }

}
