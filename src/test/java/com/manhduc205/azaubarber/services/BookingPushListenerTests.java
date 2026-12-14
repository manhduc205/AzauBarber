package com.manhduc205.azaubarber.services;

import com.google.firebase.messaging.*;
import com.manhduc205.azaubarber.events.BookingCreatedEvent;
import com.manhduc205.azaubarber.models.entities.*;
import com.manhduc205.azaubarber.repositories.*;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.List;
import static org.mockito.Mockito.*;

class BookingPushListenerTests {
    @Test
    void expiresOnlyUnregisteredDeviceAndRetriesTransientFailure() throws Exception {
        var notifications = mock(NotificationRepository.class);
        var devices = mock(DeviceTokenRepository.class);
        var fcm = mock(FirebaseMessaging.class);
        var clock = Clock.fixed(Instant.now(), ZoneOffset.UTC);
        var listener = new BookingPushListener(notifications, devices, fcm, clock);
        var item = new AdminNotification();
        item.setId(1L);
        item.setUserId("owner");
        item.setTitle("New");
        item.setContent("Booking");
        when(notifications.findByBookingId("booking")).thenReturn(List.of(item));
        var expired = device(2L);
        var valid = device(3L);
        when(devices.findByUserIdAndActiveTrue("owner")).thenReturn(List.of(expired, valid));
        when(devices.existsByIdAndTokenHashAndActiveTrue(anyLong(), anyString())).thenReturn(true);
        var dead = mock(FirebaseMessagingException.class);
        var transientError = mock(FirebaseMessagingException.class);
        when(dead.getMessagingErrorCode()).thenReturn(MessagingErrorCode.UNREGISTERED);
        when(transientError.getMessagingErrorCode()).thenReturn(MessagingErrorCode.UNAVAILABLE);
        when(fcm.send(any())).thenThrow(dead).thenThrow(transientError).thenReturn("ok");
        listener.onBooking(new BookingCreatedEvent("booking", LocalDate.now(), LocalTime.NOON, 1));
        verify(fcm, times(3)).send(any());
        verify(devices).expire(2L, "hash2", clock.instant());
        verify(devices, never()).expire(eq(3L), anyString(), any());
    }

    private DeviceToken device(long id) {
        var device = new DeviceToken();
        device.setId(id);
        device.setToken("test-" + id);
        device.setTokenHash("hash" + id);
        return device;
    }
}
