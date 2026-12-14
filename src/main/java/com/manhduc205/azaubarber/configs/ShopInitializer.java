package com.manhduc205.azaubarber.configs;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manhduc205.azaubarber.models.dtos.request.ShopSettings;
import com.manhduc205.azaubarber.models.entities.Shop;
import com.manhduc205.azaubarber.repositories.ShopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ShopInitializer implements CommandLineRunner {
    private final ShopRepository repository;
    private final ObjectMapper mapper;

    @Override
    public void run(String... args) throws Exception {
        if (repository.existsById(1)) return;

        Shop shop = new Shop();
        try (var input = new ClassPathResource("shop.json").getInputStream()) {
            shop.setSettings(mapper.readValue(input, ShopSettings.class));
        }
        repository.save(shop);
    }
}
