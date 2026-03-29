package com.codigo.booking.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PackageResponse {

    private Long id;
    private String name;
    private Long countryId;
    private String countryName;
    private String countryCode;
    private Integer credits;
    private BigDecimal price;
    private String currency;
    private Integer validityDays;
}
