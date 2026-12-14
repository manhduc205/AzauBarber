package com.manhduc205.azaubarber.models.dtos.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record PhoneRequest(@NotNull @Pattern(regexp = "0[35789][0-9]{8}") String phone) {
    public PhoneRequest {
        if (phone != null) phone = phone.replaceAll("[\\s.-]", "").replaceFirst("^\\+84", "0");
    }
}
