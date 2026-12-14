package com.manhduc205.azaubarber.configs;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.manhduc205.azaubarber.models.dtos.request.ShopSettings;
import com.manhduc205.azaubarber.models.entities.Shop;
import com.manhduc205.azaubarber.repositories.ShopRepository;
import com.manhduc205.azaubarber.repositories.ShopOwnerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class ShopInitializer implements CommandLineRunner {
    private final ShopRepository repository;
    private final ObjectMapper mapper;
    private final ShopOwnerRepository owners;

    @Value("${DEPLOY_MODE:local}")
    private String deployMode;

    @Value("${ADMIN_INITIAL_PASSWORD:}")
    private String initialPassword;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (repository.existsById(1)) return;

        if (!deployMode.equals("local") && initialPassword.isBlank()) {
            throw new IllegalArgumentException("Cần đặt ADMIN_INITIAL_PASSWORD khi tạo cửa hàng trên máy chủ");
        }
        if (!initialPassword.isBlank()) {
            if (initialPassword.length() < 12 || initialPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalArgumentException("ADMIN_INITIAL_PASSWORD cần ít nhất 12 ký tự và tối đa 72 byte");
            }
            var owner = owners.findById("0378808430").orElseThrow();
            if (owner.getRevision() == 0) {
                owner.setPasswordHash(new BCryptPasswordEncoder(11).encode(initialPassword));
            }
        }

        Shop shop = new Shop();
        try (var input = new ClassPathResource("shop.json").getInputStream()) {
            shop.setSettings(mapper.readValue(input, ShopSettings.class));
        }
        repository.save(shop);
    }
}
