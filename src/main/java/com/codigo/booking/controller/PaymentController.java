package com.codigo.booking.controller;

import com.codigo.booking.business.payment.IPaymentBusiness;
import com.codigo.booking.business.user.IUserBusiness;
import com.codigo.booking.dto.request.AddPaymentCardRequest;
import com.codigo.booking.dto.response.ApiResponse;
import com.codigo.booking.dto.response.PaymentCardResponse;
import com.codigo.booking.util.ResponseUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payment", description = "Payment card management")
@SecurityRequirement(name = "Bearer Authentication")
public class PaymentController {

    // Dr ka mocking a twet pl

    private final IPaymentBusiness paymentBusiness;
    private final IUserBusiness userBusiness;

    @PostMapping("/cards")
    @Operation(summary = "Add a payment card",
            description = "Add a new payment card for the current user")
    public ResponseEntity<ApiResponse<PaymentCardResponse>> addPaymentCard(
            @Valid @RequestBody AddPaymentCardRequest request) {
        PaymentCardResponse response = paymentBusiness.addPaymentCard(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ResponseUtil.success("Payment card added successfully", response));
    }

    @GetMapping("/cards")
    @Operation(summary = "List payment cards",
            description = "Get all payment cards for the current user")
    public ResponseEntity<ApiResponse<List<PaymentCardResponse>>> getPaymentCards() {
        Long userId = userBusiness.getCurrentUserId();
        List<PaymentCardResponse> cards = paymentBusiness.getUserPaymentCards(userId);
        return ResponseEntity.ok(ResponseUtil.success(cards));
    }

    @DeleteMapping("/cards/{cardId}")
    @Operation(summary = "Remove a payment card",
            description = "Remove a payment card from the current user's account")
    public ResponseEntity<ApiResponse<Void>> removePaymentCard(@PathVariable Long cardId) {
        Long userId = userBusiness.getCurrentUserId();
        paymentBusiness.removePaymentCard(userId, cardId);
        return ResponseEntity.ok(ResponseUtil.success("Payment card removed successfully"));
    }
}
