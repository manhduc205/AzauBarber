package com.manhduc205.azaubarber.services.impl;

import com.manhduc205.azaubarber.exceptions.ApiException;
import com.manhduc205.azaubarber.models.dtos.request.*;
import com.manhduc205.azaubarber.models.dtos.response.*;
import com.manhduc205.azaubarber.models.entities.*;
import com.manhduc205.azaubarber.repositories.*;
import com.manhduc205.azaubarber.services.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {
    private final BookingAuditRepository logs;
    private final PhoneBanRepository blocked;
    private final ShopRepository shops;
    private final Clock clock;

    @Override
    public void checkBan(String phone) {
        if (blocked.existsById(phone)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Số điện thoại đã bị chặn đặt lịch. Vui lòng liên hệ cửa hàng.");
        }
    }

    @Override
    public void record(BookingRequest request, String ip, String action, String detail, boolean warning) {
        Instant now = clock.instant();
        Instant since = now.minus(Duration.ofMinutes(10));
        int phoneCount = 1 + (int) logs.countByPhoneAndIpHashIsNotNullAndCreatedAtAfter(request.phone(), since);
        int ipCount = 1 + (int) logs.countByIpHashAndCreatedAtAfter(ip, since);
        logs.save(BookingAudit.builder().createdAt(now).phone(request.phone()).ipHash(ip)
                .appointmentDate(request.date()).startTime(LocalTime.parse(request.time()))
                .action(action).detail(detail).phoneAttempts(phoneCount).ipAttempts(ipCount)
                .warning(warning || phoneCount >= 3 || ipCount >= 5).build());
    }

    @Override
    public void recordStatus(Booking booking, boolean admin) {
        logs.save(BookingAudit.builder().phone(booking.getPhone()).createdAt(clock.instant())
                .action(booking.getStatus().name()).detail(admin ? "Chủ quán cập nhật" : "Khách tự hủy")
                .appointmentDate(booking.getAppointmentDate()).startTime(booking.getStartTime()).build());
    }

    @Override
    @Transactional(readOnly = true)
    public AuditResponse search(String phone, boolean warnings, int page) {
        if (!phone.matches("[0-9]{0,10}") || page < 0) throw ApiException.invalid("Bộ lọc không hợp lệ.");
        var result = logs.search(phone, warnings, PageRequest.of(page, 20));
        var numbers = result.stream().map(BookingAudit::getPhone).distinct().toList();
        var banned = blocked.findAllById(numbers).stream().map(PhoneBan::getPhone).collect(Collectors.toSet());
        var entries = result.stream().map(a -> new AuditResponse.Entry(a.getId(), a.getCreatedAt(),
                a.getPhone(), a.getIpHash() == null ? null : a.getIpHash().substring(0, 10),
                a.getAction(), a.getDetail(), a.getAppointmentDate(), a.getStartTime(),
                a.isWarning(), a.getPhoneAttempts(), a.getIpAttempts(), banned.contains(a.getPhone()))).toList();
        return new AuditResponse(entries, result.getTotalPages(), result.getTotalElements());
    }

    @Override
    public List<BanResponse> bans() {
        return blocked.findAll(Sort.by("createdAt").descending()).stream()
                .map(b -> new BanResponse(b.getPhone(), b.getCreatedAt(), b.getReason())).toList();
    }

    @Override
    @Transactional
    public void ban(BanRequest request) {
        shops.lockShop();
        if (blocked.existsById(request.phone())) throw ApiException.conflict("Số điện thoại đã bị chặn.");
        blocked.save(new PhoneBan(request.phone(), clock.instant(), request.reason().strip()));
        logs.save(BookingAudit.builder().phone(request.phone()).createdAt(clock.instant())
                .action("BAN").detail(request.reason().strip()).build());
    }

    @Override
    @Transactional
    public void unban(String phone) {
        shops.lockShop();
        var ban = blocked.findById(phone).orElseThrow(ApiException::missing);
        blocked.delete(ban);
        logs.save(BookingAudit.builder().phone(phone).createdAt(clock.instant())
                .action("UNBAN").detail("Chủ quán mở chặn").build());
    }
}
