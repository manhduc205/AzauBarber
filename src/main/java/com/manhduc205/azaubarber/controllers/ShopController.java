package com.manhduc205.azaubarber.controllers;

import com.manhduc205.azaubarber.services.ShopService;
import com.manhduc205.azaubarber.models.dtos.request.ShopSettings;
import com.manhduc205.azaubarber.models.dtos.response.ServiceResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class ShopController {
    private final ShopService shop;

    @GetMapping("/services")
    public List<ServiceResponse> services() {
        return shop.services(false);
    }

    @GetMapping("/shop")
    public ShopSettings settings() {
        return shop.settings().settings();
    }

    @GetMapping("/images/{id}")
    public ResponseEntity<byte[]> image(@PathVariable String id) {
        var image = shop.image(id);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .contentType(MediaType.parseMediaType(image.getContentType()))
                .body(image.getContent());
    }
}
