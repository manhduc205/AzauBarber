package com.manhduc205.azaubarber.services.impl;

import com.manhduc205.azaubarber.events.BookingCreatedEvent;
import com.manhduc205.azaubarber.exceptions.ApiException;
import com.manhduc205.azaubarber.models.dtos.request.DeviceRequest;
import com.manhduc205.azaubarber.models.dtos.response.*;
import com.manhduc205.azaubarber.models.entities.*;
import com.manhduc205.azaubarber.repositories.*;
import com.manhduc205.azaubarber.services.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {
    private final DeviceTokenRepository devices;
    private final NotificationRepository notifications;
    private final ShopOwnerRepository owners;
    private final BookingRepository bookings;
    private final RegularCustomerRepository regulars;
    private final Clock clock;

    @EventListener
    @Transactional
    public void recordBooking(BookingCreatedEvent event) {
        for (var owner : owners.findAll()) {
            var item = new AdminNotification();
            item.setUserId(owner.getPhone());
            item.setBookingId(event.bookingId());
            item.setTitle("Có lịch hẹn mới");
            item.setContent(event.time() + " ngày " + event.date().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    + " · " + event.partySize() + " người");
            item.setType("BOOKING_CREATED");
            item.setCreatedAt(clock.instant());
            notifications.save(item);
        }
    }

    @Override
    @Transactional
    public void register(String user, DeviceRequest request) {
        String id = request.deviceId().toString();
        String hash = hash(request.token());
        var existing = devices.findByTokenHash(hash);
        if (existing.isPresent() && !existing.get().getUserId().equals(user)) {
            throw ApiException.conflict("Thiết bị đã liên kết với tài khoản khác.");
        }
        var device = devices.findByUserIdAndDeviceId(user, id).orElseGet(DeviceToken::new);
        if (existing.isPresent() && existing.get() != device) {
            devices.delete(existing.get());
            devices.flush();
        }
        if (device.getId() == null) device.setCreatedAt(clock.instant());
        device.setUserId(user);
        device.setDeviceId(id);
        device.setToken(request.token());
        device.setTokenHash(hash);
        device.setDeviceType(request.deviceType());
        device.setActive(true);
        device.setUpdatedAt(clock.instant());
        devices.save(device);
    }

    private String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public void unregister(String user, UUID deviceId) {
        devices.disable(user, deviceId.toString(), clock.instant());
    }

    @Override
    @Transactional(readOnly = true)
    public InboxResponse inbox(String user, long before) {
        var rows = notifications.findTop21ByUserIdAndIdLessThanOrderByIdDesc(user, before);
        var items = rows.stream().limit(20).map(n -> new InboxResponse.Item(n.getId(), n.getBookingId(),
                n.getTitle(), n.getContent(), n.getType(), n.isRead(), n.getReadAt(), n.getCreatedAt())).toList();
        return new InboxResponse(items, notifications.countByUserIdAndReadFalse(user), rows.size() > 20);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse booking(String user, long id) {
        var item = notifications.findByIdAndUserId(id, user).orElseThrow(ApiException::missing);
        var booking = bookings.findById(item.getBookingId()).orElseThrow(ApiException::missing);
        return BookingResponse.forAdmin(booking, regulars.existsById(booking.getPhone()));
    }

    @Override
    @Transactional
    public void markRead(String user, Long id) {
        if (notifications.markRead(user, id, clock.instant()) == 0 && id != null
                && notifications.findByIdAndUserId(id, user).isEmpty()) throw ApiException.missing();
    }
}
