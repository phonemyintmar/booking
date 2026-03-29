package com.codigo.booking.dto.request;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddPaymentCardRequest {

    @NotBlank(message = "Card number is required")
    @Size(min = 13, max = 19, message = "Invalid card number")
    private String cardNumber;

    @NotBlank(message = "Card holder name is required")
    private String cardHolderName;

    @NotBlank(message = "Card type is required")
    private String cardType;

    @NotNull(message = "Expiry month is required")
    @Min(value = 1, message = "Invalid expiry month")
    @Max(value = 12, message = "Invalid expiry month")
    private Integer expMonth;

    @NotNull(message = "Expiry year is required")
    @Min(value = 2024, message = "Card is expired")
    private Integer expYear;

    private Boolean isDefault;
}
