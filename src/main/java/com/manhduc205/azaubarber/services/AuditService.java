package com.manhduc205.azaubarber.services;

import com.manhduc205.azaubarber.models.dtos.request.*;
import com.manhduc205.azaubarber.models.dtos.response.*;
import com.manhduc205.azaubarber.models.entities.Booking;
import java.util.List;

public interface AuditService {
    void checkBan(String phone);
    void record(BookingRequest request, String ip, String action, String detail, boolean warning);
    void recordStatus(Booking booking, boolean admin);
    AuditResponse search(String phone, boolean warnings, int page);
    List<BanResponse> bans();
    void ban(BanRequest request);
    void unban(String phone);
}
