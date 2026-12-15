package com.manhduc205.azaubarber.models.dtos.request;

import jakarta.validation.constraints.*;
import java.util.UUID;

public record RestoreRequest(@NotNull UUID id,
                             @NotBlank @Size(max = 64) String challenge,
                             @NotBlank @Size(max = 128) String signature) {}
