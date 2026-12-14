package com.manhduc205.azaubarber.models.dtos.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record SettingsRequest(@NotNull Long revision, @NotNull @Valid ShopSettings settings) {}
