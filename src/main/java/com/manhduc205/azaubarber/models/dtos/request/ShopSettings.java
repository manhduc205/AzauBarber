package com.manhduc205.azaubarber.models.dtos.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;
import java.util.Map;

public record ShopSettings(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 300) String address,
        @NotNull @Pattern(regexp = "0[0-9]{9,10}") String phone,
        @NotNull @Pattern(regexp = TIME) String open,
        @NotNull @Pattern(regexp = TIME) String close,
        @Min(5) @Max(240) int interval,
        @Min(1) @Max(50) int capacity,
        @NotBlank @Size(max = 250) String reminder,
        @NotNull @Pattern(regexp = LINK) String maps,
        @NotNull @Pattern(regexp = "https://(www[.])?google[.]com/maps[^ ]{0,2000}") String mapEmbed,
        @NotNull @Pattern(regexp = LINK) String facebook,
        @NotNull @Pattern(regexp = LINK) String zalo,
        @NotNull @Pattern(regexp = LINK) String tiktok,
        @NotNull @Pattern(regexp = IMAGE) String logo,
        @NotNull @Pattern(regexp = IMAGE) String shopImage,
        @NotNull @Pattern(regexp = IMAGE) String customerImage,
        @NotEmpty @Size(max = 15) List<@NotNull @Valid Slide> slides,
        @NotNull @Size(max = 100) List<@NotNull @Valid Style> styles,
        @NotNull @Size(max = 100) List<@NotNull @Pattern(regexp = IMAGE) String> work,
        @Size(max = 100) Map<@Pattern(regexp = IMAGE) String,
                @NotNull @Size(max = 19) List<@NotNull @Pattern(regexp = IMAGE) String>> workExtras
) {
    public ShopSettings {
        // Giữ danh sách ảnh bìa cũ. Mỗi bìa có thể có thêm các góc chụp khác.
        if (workExtras == null) workExtras = Map.of();
    }

    public static final String TIME = "([01][0-9]|2[0-3]):[0-5][0-9]";
    private static final String LINK = "https://[^ ]{1,2048}";
    private static final String IMAGE = "/images/[a-z0-9-]+[.]webp|/api/v1/images/[a-f0-9-]{36}";

    public record Slide(@NotNull @Pattern(regexp = IMAGE) String image,
                        @NotBlank @Size(max = 120) String alt,
                        @NotBlank @Size(max = 60) String tag,
                        @NotBlank @Size(max = 150) String title,
                        @NotBlank @Size(max = 100) String mobile,
                        @NotBlank @Size(max = 500) String text) {}

    public record Style(@NotNull @Pattern(regexp = IMAGE) String image,
                        @NotBlank @Size(max = 100) String name,
                        @NotBlank @Size(max = 300) String description,
                        @NotBlank @Size(max = 120) String shortText,
                        @Size(max = 19) List<@NotNull @Pattern(regexp = IMAGE) String> extraImages) {
        // Ảnh chính luôn đứng trước. Kiểu tóc cũ chỉ có trường image.
        public Style {
            if (extraImages == null) extraImages = List.of();
        }
    }
}
