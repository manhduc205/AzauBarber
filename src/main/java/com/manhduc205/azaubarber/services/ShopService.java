package com.manhduc205.azaubarber.services;

import com.manhduc205.azaubarber.models.dtos.request.*;
import com.manhduc205.azaubarber.models.dtos.response.ServiceResponse;
import com.manhduc205.azaubarber.models.entities.ShopImage;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ShopService {
    SettingsRequest settings();
    SettingsRequest update(SettingsRequest request);
    List<ServiceResponse> services(boolean admin);
    ServiceResponse saveService(String id, ServiceRequest request);
    void deleteService(String id);
    String upload(MultipartFile file);
    ShopImage image(String id);
}
