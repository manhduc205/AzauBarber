package com.manhduc205.azaubarber.models.dtos.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.manhduc205.azaubarber.models.entities.Booking;
import com.manhduc205.azaubarber.models.enums.BookingStatus;

import java.time.LocalDate;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record BookingResponse(String id, String phone, String customerName, int partySize, LocalDate date, String time,
                              String endTime, List<ServiceResponse> services, long total, BookingStatus status) {

    public static BookingResponse from(Booking booking, boolean admin) {
        return new BookingResponse(booking.getId(), admin ? booking.getPhone() : null,
                admin ? booking.getCustomerName() : null, booking.getPartySize(),
                booking.getAppointmentDate(), booking.getStartTime().toString(), booking.getEndTime().toString(),
                booking.getServices(), booking.getTotal(), booking.getStatus());
    }
}
