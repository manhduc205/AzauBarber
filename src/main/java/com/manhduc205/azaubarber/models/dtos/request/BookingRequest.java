package com.manhduc205.azaubarber.models.dtos.request;

import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public record BookingRequest(
        @NotNull @Pattern(regexp = "0[35789][0-9]{8}") String phone,
        @Min(1) @Max(50) int partySize,
        @NotNull LocalDate date,
        @NotNull @Pattern(regexp = ShopSettings.TIME) String time,
        @NotEmpty @Size(max = 30) List<@NotBlank @Size(max = 42) String> serviceIds,
        @Size(max = 60) @Pattern(regexp = "[^\\p{Cc}\\p{Cf}]+") String customerName
) {
    public BookingRequest {
        customerName = customerName == null || customerName.isBlank() ? null : customerName.strip();
    }
}
