package com.manhduc205.azaubarber.services.impl;

import com.manhduc205.azaubarber.events.BookingCreatedEvent;
import com.manhduc205.azaubarber.exceptions.ApiException;
import com.manhduc205.azaubarber.models.dtos.request.*;
import com.manhduc205.azaubarber.models.dtos.response.*;
import com.manhduc205.azaubarber.models.entities.Booking;
import com.manhduc205.azaubarber.models.entities.RegularCustomer;
import com.manhduc205.azaubarber.models.entities.ServicePackage;
import com.manhduc205.azaubarber.models.enums.BookingStatus;
import com.manhduc205.azaubarber.models.enums.Period;
import com.manhduc205.azaubarber.repositories.*;
import com.manhduc205.azaubarber.services.BookingService;
import com.manhduc205.azaubarber.services.RequestLimiter;
import com.manhduc205.azaubarber.services.AuditService;
import com.manhduc205.azaubarber.configs.SlotSocket;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import static com.manhduc205.azaubarber.models.enums.BookingStatus.*;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private final ShopRepository shops;
    private final ServicePackageRepository packages;
    private final BookingRepository bookings;
    private final RegularCustomerRepository regulars;
    private final Clock clock;
    private final AuditService audit;
    private final ApplicationEventPublisher events;
    private final RequestLimiter limiter;
    private final ShopOwnerRepository owners;

    @Value("${app.booking-window-minutes}")
    private int windowMinutes;
    @Value("${app.max-phones-per-ip}")
    private int maxPhonesPerIp;
    @Value("${app.max-per-phone}")
    private int maxPerPhone;

    @Override
    @Transactional(readOnly = true)
    public List<SlotResponse> slots(LocalDate date, List<String> serviceIds, int partySize) {
        return schedule(shops.current().getSettings(), date, partySize, duration(select(serviceIds)));
    }

    private List<ServiceResponse> select(List<String> ids) {
        List<String> baseIds = ids.stream().map(id -> id.replaceFirst(":child$", "")).toList();
        if (ids.isEmpty() || ids.size() > 30 || new HashSet<>(baseIds).size() != ids.size()) {
            throw ApiException.invalid("Danh sách dịch vụ không hợp lệ.");
        }
        Map<String, ServiceResponse> selected = new HashMap<>();
        for (ServicePackage item : packages.findAllById(baseIds)) {
            if (!item.isActive()) continue;
            var service = ServiceResponse.from(item);
            selected.put(service.id(), service);
            if (service.childPrice() != null) selected.put(service.id() + ":child", service.forChild());
        }
        if (!selected.keySet().containsAll(ids)) throw ApiException.invalid("Dịch vụ không còn khả dụng.");
        return ids.stream().map(selected::get).toList();
    }

    private int duration(List<ServiceResponse> services) {
        return services.stream().mapToInt(ServiceResponse::durationMinutes).sum();
    }

    private List<SlotResponse> schedule(ShopSettings shop, LocalDate date, int partySize, int duration) {
        LocalDateTime now = LocalDateTime.now(clock);
        long days = ChronoUnit.DAYS.between(now.toLocalDate(), date);
        if (days < 0 || days >= 7 || partySize < 1 || partySize > 50) {
            throw ApiException.invalid("Ngày hẹn hoặc số người không hợp lệ.");
        }

        // Mỗi khoảng thời gian phục vụ chỉ nhận một nhóm. Lịch cũ có thể lệch bước giờ mới.
        BitSet occupied = new BitSet(24 * 60);
        for (Booking b : bookings.findByAppointmentDateAndStatusNot(date, CANCELLED)) {
            occupied.set(minute(b.getStartTime()), minute(b.getEndTime()));
        }

        int open = minute(LocalTime.parse(shop.open()));
        int close = minute(LocalTime.parse(shop.close()));
        List<SlotResponse> result = new ArrayList<>();
        for (int start = open; start < close; start += shop.interval()) {
            LocalTime time = LocalTime.of(start / 60, start % 60);
            int nextBusy = occupied.nextSetBit(start);
            boolean available = partySize <= shop.capacity() && date.atTime(time).isAfter(now)
                    && start + duration <= close && (nextBusy < 0 || nextBusy >= start + duration);
            result.add(new SlotResponse(time.toString(), available));
        }
        return result;
    }

    private int minute(LocalTime time) {
        return time.toSecondOfDay() / 60;
    }

    @Override
    // Từ chối nghiệp vụ xảy ra trước khi lưu phiếu. Vẫn commit bản ghi cảnh báo khi trả lỗi.
    @Transactional(noRollbackFor = ApiException.class)
    public BookingResponse create(BookingRequest request, String key, String ip) {
        // Khóa trước mọi truy vấn để lượt sau luôn thấy phiếu vừa được commit.
        ShopSettings shop = shops.lockShop().getSettings();
        try {
            Booking previous = bookings.findByRequestKey(key).orElse(null);
            if (previous != null) return replay(previous, request);
            audit.checkBan(request.phone());
            checkLimits(ip, request.phone());
            Booking booking = reserve(request, key, ip, shop);
            audit.record(request, ip, "BOOKED", "Đặt lịch thành công", false);
            events.publishEvent(new BookingCreatedEvent(booking.getId(), booking.getAppointmentDate(),
                    booking.getStartTime(), booking.getPartySize()));
            events.publishEvent(new SlotSocket.Changed(request.date()));
            return BookingResponse.from(booking);
        } catch (ApiException ex) {
            String action = switch (ex.getStatus()) {
                case TOO_MANY_REQUESTS -> "LIMITED";
                case FORBIDDEN -> "BLOCKED";
                case CONFLICT -> "CONFLICT";
                default -> "INVALID";
            };
            audit.record(request, ip, action, ex.getMessage(),
                    ex.getStatus() == HttpStatus.TOO_MANY_REQUESTS || ex.getStatus() == HttpStatus.FORBIDDEN);
            throw ex;
        }
    }

    private Booking reserve(BookingRequest request, String key, String ip, ShopSettings shop) {
        List<ServiceResponse> selected = select(request.serviceIds());
        int minutes = duration(selected);
        boolean available = schedule(shop, request.date(), request.partySize(), minutes).stream()
                .anyMatch(slot -> slot.time().equals(request.time()) && slot.available());
        if (!available) throw ApiException.conflict("Khung giờ không còn trống.");

        LocalTime start = LocalTime.parse(request.time());
        Booking booking = Booking.builder()
                .requestKey(key)
                .phone(request.phone())
                .customerName(request.customerName())
                .ipHash(ip)
                .createdAt(clock.instant())
                .appointmentDate(request.date())
                .partySize(request.partySize())
                .startTime(start)
                .endTime(start.plusMinutes(minutes))
                .services(selected)
                .total(selected.stream().mapToLong(ServiceResponse::price).sum())
                .status(CONFIRMED).build();
        return bookings.save(booking);
    }

    private BookingResponse replay(Booking previous, BookingRequest request) {
        if (!previous.getPhone().equals(request.phone()) || previous.getPartySize() != request.partySize()
                || !Objects.equals(previous.getCustomerName(), request.customerName())
                || !previous.getAppointmentDate().equals(request.date())
                || !previous.getStartTime().toString().equals(request.time())
                || !previous.getServices().stream().map(ServiceResponse::id).toList().equals(request.serviceIds())) {
            throw ApiException.conflict("Khóa yêu cầu đã dùng cho một lịch khác.");
        }
        return BookingResponse.from(previous);
    }

    private void checkLimits(String ip, String phone) {
        Instant since = clock.instant().minus(windowMinutes, ChronoUnit.MINUTES);
        List<String> phones = bookings.recentPhones(ip, since);
        if (phones.size() >= maxPhonesPerIp && !phones.contains(phone)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Một IP đặt quá nhiều số điện thoại khác nhau.");
        }
        if (bookings.countByPhoneAndCreatedAtAfter(phone, since) >= maxPerPhone) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Số điện thoại vượt giới hạn đặt lịch.");
        }
    }

    @Override
    public List<BookingResponse> lookup(String phone, String ip) {
        limiter.check("lookup:" + ip, 30);
        if (owners.existsById(phone)) throw ApiException.invalid("Hãy nhập mật khẩu chủ quán.");
        return bookings.findByPhoneOrderByAppointmentDateDescStartTimeDesc(phone).stream()
                .map(BookingResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> appointments(LocalDate date) {
        var rows = bookings.findByAppointmentDateOrderByStartTimeAsc(date);
        var phones = rows.stream().map(Booking::getPhone).distinct().toList();
        var marked = regulars.findAllById(phones).stream().map(RegularCustomer::getPhone).collect(Collectors.toSet());
        return rows.stream().map(b -> BookingResponse.forAdmin(b, marked.contains(b.getPhone()))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerRankingResponse customers(String phone, boolean regularOnly, int page) {
        if (!phone.matches("[0-9]{0,10}") || page < 0) throw ApiException.invalid("Bộ lọc không hợp lệ.");
        var result = bookings.customerRanking(phone, regularOnly, PageRequest.of(page, 20));
        var entries = result.stream().map(row -> new CustomerRankingResponse.Entry(
                row.getPhone(), row.getCustomerName(), row.getCompleted(), row.getLastVisit(),
                row.getRegularPhone() != null)).toList();
        return new CustomerRankingResponse(entries, result.getPageable().getOffset(), result.getTotalPages(), result.getTotalElements());
    }

    @Override
    @Transactional
    public void setRegular(String phone, boolean value) {
        shops.lockShop();
        if (!value) {
            regulars.deleteById(phone);
            return;
        }
        if (!bookings.existsByPhoneAndStatus(phone, COMPLETED)) {
            throw ApiException.invalid("Khách chưa có lịch hẹn hoàn thành.");
        }
        regulars.save(new RegularCustomer(phone));
    }

    @Override
    @Transactional
    public void cancel(String id, String key) {
        Booking booking = lockBooking(id);
        if (!booking.getRequestKey().equals(key)) throw ApiException.missing();
        if (!future(booking)) throw ApiException.conflict("Lịch đã bắt đầu.");
        transition(booking, CANCELLED);
        audit.recordStatus(booking, false);
    }

    @Override
    @Transactional
    public void changeStatus(String id, BookingStatus status, Long amount) {
        Booking booking = lockBooking(id);
        if (status == COMPLETED && future(booking)) throw ApiException.conflict("Lịch chưa bắt đầu.");
        if (status == COMPLETED) {
            long min = booking.getTotal();
            long max = booking.getServices().stream()
                    .mapToLong(s -> s.maxPrice() == null ? s.price() : s.maxPrice()).sum();
            if (amount == null && min != max) throw ApiException.invalid("Nhập số tiền thực thu.");
            if (amount != null && (amount < min || amount > max)) {
                throw ApiException.invalid("Số tiền nằm ngoài khoảng giá trên phiếu.");
            }
            if (amount != null) booking.setTotal(amount);
        }
        transition(booking, status);
        audit.recordStatus(booking, true);
    }

    private Booking lockBooking(String id) {
        shops.lockShop();
        return bookings.findById(id).orElseThrow(ApiException::missing);
    }

    private boolean future(Booking booking) {
        return booking.getAppointmentDate().atTime(booking.getStartTime()).isAfter(LocalDateTime.now(clock));
    }

    private void transition(Booking booking, BookingStatus status) {
        if (booking.getStatus() != CONFIRMED || status == CONFIRMED) {
            throw ApiException.conflict("Không thể chuyển trạng thái phiếu.");
        }
        booking.setStatus(status);
        events.publishEvent(new SlotSocket.Changed(booking.getAppointmentDate()));
    }

    @Override
    @Transactional(readOnly = true)
    public StatisticsResponse statistics(LocalDate date, Period period) {
        LocalDate start = switch (period) {
            case WEEK -> date.with(DayOfWeek.MONDAY);
            case MONTH -> date.withDayOfMonth(1);
            case YEAR -> date.withDayOfYear(1);
        };
        LocalDate end = switch (period) {
            case WEEK -> start.plusWeeks(1);
            case MONTH -> start.plusMonths(1);
            case YEAR -> start.plusYears(1);
        };
        var s = bookings.summarize(start, end);
        return new StatisticsResponse(s.getBookings(), s.getCustomers(), s.getGuests(),
                s.getConfirmed(), s.getCompleted(), s.getCancelled(), s.getRevenue(), s.getProjectedRevenue(),
                series(start, end, period));
    }

    private List<StatisticsResponse.Point> series(LocalDate start, LocalDate end, Period period) {
        LocalDate monday = start.with(DayOfWeek.MONDAY);
        int size = switch (period) {
            case WEEK -> 7;
            case MONTH -> 1 + (int) ChronoUnit.WEEKS.between(monday, end.minusDays(1));
            case YEAR -> 12;
        };
        var buckets = new ArrayList<List<BookingRepository.ChartRow>>();
        for (int i = 0; i < size; i++) buckets.add(new ArrayList<>());
        for (var row : bookings.chartRows(start, end)) {
            int index = switch (period) {
                case WEEK -> row.getAppointmentDate().getDayOfWeek().getValue() - 1;
                case MONTH -> (int) ChronoUnit.WEEKS.between(monday, row.getAppointmentDate());
                case YEAR -> row.getAppointmentDate().getMonthValue() - 1;
            };
            buckets.get(index).add(row);
        }

        var dayMonth = DateTimeFormatter.ofPattern("dd/MM");
        List<StatisticsResponse.Point> points = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            var rows = buckets.get(i);
            Set<String> customers = new HashSet<>();
            int guests = 0, completed = 0, cancelled = 0;
            int completedGuests = 0, cancelledGuests = 0;
            for (var row : rows) {
                if (row.getStatus() == CANCELLED) {
                    cancelled++;
                    cancelledGuests += row.getPartySize();
                } else {
                    customers.add(row.getPhone());
                    guests += row.getPartySize();
                    if (row.getStatus() == COMPLETED) {
                        completed++;
                        completedGuests += row.getPartySize();
                    }
                }
            }
            String label = "T" + (i + 1);
            if (period == Period.WEEK) {
                label = start.plusDays(i).format(dayMonth);
            } else if (period == Period.MONTH) {
                LocalDate first = i == 0 ? start : monday.plusWeeks(i);
                LocalDate last = i == size - 1 ? end.minusDays(1) : monday.plusWeeks(i).plusDays(6);
                label = first.format(dayMonth) + " – " + last.format(dayMonth);
            }
            points.add(new StatisticsResponse.Point(label, rows.size(), customers.size(), guests, completed, cancelled,
                    completedGuests, cancelledGuests));
        }
        return points;
    }
}
