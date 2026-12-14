package com.manhduc205.azaubarber.models.entities;

import com.manhduc205.azaubarber.models.dtos.request.ShopSettings;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Shop {
    @Id
    private Integer id = 1;
    @JdbcTypeCode(SqlTypes.JSON)
    private ShopSettings settings;
    @Version
    private Long revision;
}
