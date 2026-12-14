package com.manhduc205.azaubarber.controllers;

import com.manhduc205.azaubarber.configs.ClientAddress;
import com.manhduc205.azaubarber.services.BookingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Pattern;
import com.manhduc205.azaubarber.models.dtos.request.*;
import com.manhduc205.azaubarber.models.dtos.response.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class BookingController {
    private final BookingService bookings;
    private final ClientAddress address;

    @GetMapping("/slots")
    public List<SlotResponse> slots(@RequestParam LocalDate date, @RequestParam List<String> serviceIds,
                                    @RequestParam(defaultValue = "1") int partySize) {
        return bookings.slots(date, serviceIds, partySize);
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse book(@Valid @RequestBody BookingRequest body,
                                @RequestHeader("Idempotency-Key") @Pattern(regexp = "[a-zA-Z0-9_-]{1,100}") String key,
                                HttpServletRequest request) {
        return bookings.create(body, key, address.hash(request));
    }

    @PostMapping("/bookings/lookup")
    public List<BookingResponse> lookup(@Valid @RequestBody PhoneRequest body, HttpServletRequest request) {
        return bookings.lookup(body.phone(), address.hash(request));
    }

    @DeleteMapping("/bookings/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable String id, @RequestHeader("Idempotency-Key") String key) {
        bookings.cancel(id, key);
    }
}
