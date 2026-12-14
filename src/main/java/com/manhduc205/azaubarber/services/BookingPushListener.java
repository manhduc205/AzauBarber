package com.manhduc205.azaubarber.services;

import com.google.firebase.messaging.*;
import com.manhduc205.azaubarber.events.BookingCreatedEvent;
import com.manhduc205.azaubarber.models.entities.*;
import com.manhduc205.azaubarber.repositories.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import java.time.Clock;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "firebase.enabled", havingValue = "true")
public class BookingPushListener {
    private final NotificationRepository notifications;
    private final DeviceTokenRepository devices;
    private final FirebaseMessaging messaging;
    private final Clock clock;

    @Async("pushExecutor")
    @TransactionalEventListener
    public void onBooking(BookingCreatedEvent event) {
        for (var item : notifications.findByBookingId(event.bookingId())) {
            for (var device : devices.findByUserIdAndActiveTrue(item.getUserId())) {
                send(item, device);
            }
        }
    }

    void send(AdminNotification item, DeviceToken device) {
        // Dữ liệu khách chỉ được lấy từ API quản trị sau khi xác thực.
        Message message = Message.builder().setToken(device.getToken())
                .putData("notificationId", item.getId().toString())
                .putData("title", item.getTitle()).putData("body", item.getContent())
                .setWebpushConfig(WebpushConfig.builder().putHeader("TTL", "3600").build())
                .build();
        for (int attempt = 1; attempt <= 3; attempt++) {
            if (!devices.existsByIdAndTokenHashAndActiveTrue(device.getId(), device.getTokenHash())) return;
            try {
                messaging.send(message);
                log.info("FCM đã nhận thông báo {} cho thiết bị {}", item.getId(), device.getId());
                return;
            } catch (FirebaseMessagingException ex) {
                var code = ex.getMessagingErrorCode();
                log.warn("FCM thông báo {}, thiết bị {}, lần {} lỗi {}", item.getId(), device.getId(), attempt, code);
                if (code == MessagingErrorCode.UNREGISTERED) {
                    devices.expire(device.getId(), device.getTokenHash(), clock.instant());
                    return;
                }
                if (attempt == 3 || (code != MessagingErrorCode.UNAVAILABLE && code != MessagingErrorCode.INTERNAL
                        && code != MessagingErrorCode.QUOTA_EXCEEDED)) return;
                try {
                    Thread.sleep((code == MessagingErrorCode.QUOTA_EXCEEDED ? 60000L : 1500L) * attempt);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }
}
