package com.manhduc205.azaubarber.services;

import com.manhduc205.azaubarber.models.dtos.request.BookingRequest;
import com.manhduc205.azaubarber.models.dtos.response.*;
import com.manhduc205.azaubarber.models.enums.BookingStatus;
import com.manhduc205.azaubarber.models.enums.Period;

import java.time.LocalDate;
import java.util.List;

public interface BookingService {
    List<SlotResponse> slots(LocalDate date, List<String> serviceIds, int partySize);
    BookingResponse create(BookingRequest request, String key, String ip);
    List<BookingResponse> lookup(String phone, String ip);
    void cancel(String id, String key);
    List<BookingResponse> appointments(LocalDate date);
    void changeStatus(String id, BookingStatus status, Long amount);
    StatisticsResponse statistics(LocalDate date, Period period);
    CustomerRankingResponse customers(String phone, boolean regularOnly, int page);
    void setRegular(String phone, boolean value);
}
