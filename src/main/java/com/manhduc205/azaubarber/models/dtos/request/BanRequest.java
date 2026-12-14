package com.manhduc205.azaubarber.models.dtos.request;

import jakarta.validation.constraints.*;

public record BanRequest(@NotNull @Pattern(regexp = "0[35789][0-9]{8}") String phone,
                         @NotBlank @Size(max = 250) String reason) {}
