package com.manhduc205.azaubarber.models.dtos.request;

import jakarta.validation.constraints.*;
import java.util.UUID;

public record DeviceRequest(@NotNull UUID deviceId,
                            @NotBlank @Size(max = 4096) @Pattern(regexp = "\\S+") String token,
                            @NotBlank @Size(max = 50) String deviceType) {}
