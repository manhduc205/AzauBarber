package com.manhduc205.azaubarber.models.dtos.response;

import com.manhduc205.azaubarber.models.entities.ServicePackage;

public record ServiceResponse(String id, String name, String description, long price,
                              Long maxPrice, Long childPrice, int durationMinutes, int sortOrder, boolean active) {

    public static ServiceResponse from(ServicePackage item) {
        return new ServiceResponse(item.getId(), item.getName(), item.getDescription(), item.getPrice(),
                item.getMaxPrice(), item.getChildPrice(), item.getDurationMinutes(), item.getSortOrder(), item.isActive());
    }

    public ServiceResponse forChild() {
        return new ServiceResponse(id + ":child", name + " trẻ em", description, childPrice,
                null, null, durationMinutes, sortOrder, active);
    }
}
