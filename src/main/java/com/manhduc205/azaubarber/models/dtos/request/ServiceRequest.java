package com.manhduc205.azaubarber.models.dtos.request;

import jakarta.validation.constraints.*;

public record ServiceRequest(
        @NotBlank @Size(max = 120) String name,
        @NotNull @Size(max = 500) String description,
        @NotNull @Min(0) @Max(100000000) Long price,
        @Min(0) @Max(100000000) Long maxPrice,
        @Min(0) @Max(100000000) Long childPrice,
        @Min(5) @Max(720) int durationMinutes,
        @Min(0) @Max(9999) int sortOrder,
        @NotNull Boolean active
) {}
