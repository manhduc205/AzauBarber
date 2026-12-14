package com.manhduc205.azaubarber.services;

import com.manhduc205.azaubarber.models.dtos.request.DeviceRequest;
import com.manhduc205.azaubarber.models.dtos.response.*;
import java.util.UUID;

public interface NotificationService {
    void register(String user, DeviceRequest device);
    void unregister(String user, UUID deviceId);
    InboxResponse inbox(String user, long before);
    BookingResponse booking(String user, long id);
    void markRead(String user, Long id);
}
