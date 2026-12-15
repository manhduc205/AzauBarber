package com.manhduc205.azaubarber.services.impl;

import com.manhduc205.azaubarber.exceptions.ApiException;
import com.manhduc205.azaubarber.models.dtos.request.*;
import com.manhduc205.azaubarber.models.dtos.response.ServiceResponse;
import com.manhduc205.azaubarber.models.entities.*;
import com.manhduc205.azaubarber.repositories.*;
import com.manhduc205.azaubarber.services.ShopService;
import com.manhduc205.azaubarber.configs.SlotSocket;
import org.springframework.context.ApplicationEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ShopServiceImpl implements ShopService {

    private final ShopRepository shops;
    private final ApplicationEventPublisher events;
    private final ServicePackageRepository packages;
    private final ShopImageRepository images;

    @Override
    public SettingsRequest settings() {
        Shop shop = shops.current();
        return new SettingsRequest(shop.getRevision(), shop.getSettings());
    }

    @Override
    @Transactional
    public SettingsRequest update(SettingsRequest request) {
        Shop shop = shops.lockShop();
        if (!shop.getRevision().equals(request.revision())) {
            throw ApiException.conflict("Cấu hình đã thay đổi, hãy tải lại trang.");
        }
        ShopSettings settings = request.settings();
        if (!LocalTime.parse(settings.open()).isBefore(LocalTime.parse(settings.close()))) {
            throw ApiException.invalid("Giờ đóng cửa phải sau giờ mở cửa.");
        }
        settings.styles().forEach(style -> validateAlbum(style.image(), style.extraImages()));
        if (!settings.work().containsAll(settings.workExtras().keySet())) {
            throw ApiException.invalid("Ảnh chính của Dấu ấn Barber chưa có trong danh sách.");
        }
        settings.workExtras().forEach(this::validateAlbum);
        shop.setSettings(settings);
        shops.flush();
        events.publishEvent(new SlotSocket.Changed(null));
        return settings();
    }

    private void validateAlbum(String cover, List<String> extras) {
        if (extras.contains(cover) || extras.stream().distinct().count() != extras.size()) {
            throw ApiException.invalid("Ảnh trong cùng một bộ không được trùng nhau.");
        }
    }

    @Override
    public List<ServiceResponse> services(boolean admin) {
        return packages.findAllByOrderBySortOrderAscIdAsc().stream()
                .filter(item -> admin || item.isActive())
                .map(ServiceResponse::from).toList();
    }

    @Override
    @Transactional
    public ServiceResponse saveService(String id, ServiceRequest request) {
        shops.lockShop();
        if (id != null && !packages.existsById(id)) throw ApiException.missing();
        if (request.maxPrice() != null && request.maxPrice() <= request.price()) {
            throw ApiException.invalid("Giá tối đa phải lớn hơn giá khởi điểm.");
        }
        if (!request.active()) checkRemaining(id);

        ServicePackage item = ServicePackage.builder()
                .id(id == null ? UUID.randomUUID().toString() : id)
                .name(request.name().strip())
                .description(request.description().strip())
                .price(request.price())
                .maxPrice(request.maxPrice())
                .childPrice(request.childPrice())
                .durationMinutes(request.durationMinutes())
                .sortOrder(request.sortOrder())
                .active(request.active()).build();
        return ServiceResponse.from(packages.save(item));
    }

    @Override
    @Transactional
    public void deleteService(String id) {
        shops.lockShop();
        if (!packages.existsById(id)) throw ApiException.missing();
        checkRemaining(id);
        packages.deleteById(id);
    }

    private void checkRemaining(String id) {
        if (services(false).stream().allMatch(item -> item.id().equals(id))) {
            throw ApiException.conflict("Cần giữ ít nhất một dịch vụ đang mở.");
        }
    }

    @Override
    public String upload(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            String type = detectType(bytes);
            ShopImage image = images.save(new ShopImage(null, type, bytes));
            return "/api/v1/images/" + image.getId();
        } catch (IOException ex) {
            throw ApiException.invalid("Không đọc được ảnh.");
        }
    }

    private String detectType(byte[] bytes) throws IOException {
        try (var input = ImageIO.createImageInputStream(new java.io.ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw ApiException.invalid("Chọn ảnh JPG hoặc PNG.");
            var reader = readers.next();
            try {
                reader.setInput(input);
                String type = reader.getFormatName().toLowerCase(java.util.Locale.ROOT);
                long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
                if (!List.of("jpeg", "png").contains(type) || pixels > 100_000_000) {
                    throw ApiException.invalid("Chọn ảnh JPG hoặc PNG tối đa 100 megapixel.");
                }
                // Kiểm tra được ảnh độ phân giải cao mà không giải mã toàn bộ vào RAM.
                var options = reader.getDefaultReadParam();
                int step = Math.max(1, (int) Math.ceil(Math.sqrt(pixels / 4_000_000.0)));
                options.setSourceSubsampling(step, step, 0, 0);
                reader.read(0, options);
                return "image/" + type;
            } finally {
                reader.dispose();
            }
        }
    }

    @Override
    public ShopImage image(String id) {
        return images.findById(id).orElseThrow(ApiException::missing);
    }
}
