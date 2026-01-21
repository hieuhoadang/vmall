package org.vti.dtn2504.notificationservice.service;

import jakarta.mail.*;

import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.vti.dtn2504.notificationservice.dto.request.SendNotificationRequest;
import org.vti.dtn2504.notificationservice.dto.response.NotificationResponse;
import org.vti.dtn2504.notificationservice.entity.EmailAccount;
import org.vti.dtn2504.notificationservice.entity.Notification;
import org.vti.dtn2504.notificationservice.repository.EmailAccountRepository;
import org.vti.dtn2504.notificationservice.repository.NotificationRepository;


import java.time.LocalDateTime;
import java.util.List;
import java.util.Properties;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final EmailAccountRepository emailAccountRepository;

    // Nhận từ mall-service
    @Transactional
    public NotificationResponse sendNotification(SendNotificationRequest request) {
        Notification notification = Notification.builder()
                .orderId(request.getOrderId())
                .userId(request.getUserId())
                .type(request.getType())
                .channel(request.getChannel())
                .recipient(request.getRecipient())
                .content(request.getContent())
                .status("PENDING")
                .retryCount(0)
                .build();

        notification = notificationRepository.save(notification);
        log.info("Đã lưu notification: ID={}, Type={}", notification.getId(), notification.getType());

        // Gửi async
        sendAsync(notification);

        return toResponse(notification);
    }

    @Async
    public void sendAsync(Notification notification) {
        try {
            if ("EMAIL".equals(notification.getChannel())) {
                sendEmail(notification);
            }
            // SMS/PUSH sau này
            notification.setStatus("SENT");
            notification.setSentAt(LocalDateTime.now());
        } catch (Exception e) {
            handleFailure(notification, e);
        } finally {
            notificationRepository.save(notification);
        }
    }

    private void sendEmail(Notification notification) throws MessagingException {
        EmailAccount account = emailAccountRepository.findByActiveTrue()
                .orElseThrow(() -> new RuntimeException("No active email account found"));

        Properties props = new Properties();
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");

        Session session = Session.getInstance(props, new Authenticator() {
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(account.getUsername(), account.getAppPassword());
            }
        });

        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(account.getUsername()));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(notification.getRecipient()));
        message.setSubject("VMall Notification - " + notification.getType());
        message.setText(notification.getContent());

        Transport.send(message);

        log.info("Email sent to {}", notification.getRecipient());
    }

    private void handleFailure(Notification notification, Exception e) {
        notification.setRetryCount(notification.getRetryCount() + 1);
        notification.setErrorMessage(e.getMessage());

        if (notification.getRetryCount() >= 5) {
            notification.setStatus("FAILED");
            log.error("Notification failed permanently: ID {}", notification.getId());
        } else {
            notification.setStatus("PENDING");
            log.warn("Notification failed, retry {}: ID {}", notification.getRetryCount(), notification.getId());
        }
    }

    @Scheduled(fixedRate = 60000)
    public void retryPending() {
        List<Notification> pending = notificationRepository.findByStatus("PENDING");
        pending.forEach(this::sendAsync);
    }

    private NotificationResponse toResponse(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .type(n.getType())
                .channel(n.getChannel())
                .recipient(n.getRecipient())
                .status(n.getStatus())
                .sentAt(n.getSentAt())
                .createdAt(n.getCreatedAt())
                .build();
    }

}
