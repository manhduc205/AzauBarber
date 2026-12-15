package com.manhduc205.azaubarber.controllers;

import com.manhduc205.azaubarber.models.enums.BookingStatus;
import com.manhduc205.azaubarber.models.enums.Period;
import com.manhduc205.azaubarber.services.BookingService;
import com.manhduc205.azaubarber.services.ShopService;
import com.manhduc205.azaubarber.models.dtos.request.*;
import com.manhduc205.azaubarber.models.dtos.response.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin")
public class AdminController {
    private final BookingService bookings;
    private final ShopService shop;

    @GetMapping("/bookings")
    public List<BookingResponse> appointments(@RequestParam LocalDate date) {
        return bookings.appointments(date);
    }

    @PatchMapping("/bookings/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void status(@PathVariable String id, @RequestParam BookingStatus status,
                       @RequestParam(required = false) Long amount) {
        bookings.changeStatus(id, status, amount);
    }

    @GetMapping("/statistics")
    public StatisticsResponse statistics(@RequestParam LocalDate date, @RequestParam(defaultValue = "WEEK") Period period) {
        return bookings.statistics(date, period);
    }

    @GetMapping("/customers")
    public CustomerRankingResponse customers(@RequestParam(defaultValue = "") String phone,
                                             @RequestParam(defaultValue = "false") boolean regularOnly,
                                             @RequestParam(defaultValue = "0") int page) {
        return bookings.customers(phone, regularOnly, page);
    }

    @PutMapping("/customers/regular")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setRegular(@Valid @RequestBody PhoneRequest customer, @RequestParam boolean value) {
        bookings.setRegular(customer.phone(), value);
    }

    @GetMapping("/shop")
    public SettingsRequest settings() {
        return shop.settings();
    }

    @PutMapping("/shop")
    public SettingsRequest update(@Valid @RequestBody SettingsRequest request) {
        return shop.update(request);
    }

    @GetMapping("/services")
    public List<ServiceResponse> services() {
        return shop.services(true);
    }

    @PostMapping("/services")
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceResponse create(@Valid @RequestBody ServiceRequest request) {
        return shop.saveService(null, request);
    }

    @PutMapping("/services/{id}")
    public ServiceResponse update(@PathVariable String id, @Valid @RequestBody ServiceRequest request) {
        return shop.saveService(id, request);
    }

    @DeleteMapping("/services/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        shop.deleteService(id);
    }

    @PostMapping("/images")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> upload(@RequestParam MultipartFile file) {
        return Map.of("url", shop.upload(file));
    }
}
