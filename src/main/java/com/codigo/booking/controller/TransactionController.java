package com.codigo.booking.controller;

import com.codigo.booking.business.user.IUserBusiness;
import com.codigo.booking.database.entity.Transaction;
import com.codigo.booking.dto.response.ApiResponse;
import com.codigo.booking.dto.response.TransactionResponse;
import com.codigo.booking.service.TransactionService;
import com.codigo.booking.util.ResponseUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
@Tag(name = "Transaction", description = "Transaction history and auditing")
@SecurityRequirement(name = "Bearer Authentication")
public class TransactionController {

    private final TransactionService transactionService;
    private final IUserBusiness userBusiness;

    @GetMapping("/my-transactions")
    @Operation(summary = "Get my transaction history", description = "Get all transactions for the current user in descending order by creation date")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getMyTransactions() {
        Long userId = userBusiness.getCurrentUserId();
        List<Transaction> transactions = transactionService.getUserTransactions(userId);
        List<TransactionResponse> responses = transactions.stream()
                .map(this::mapToTransactionResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ResponseUtil.success(responses));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get transaction history for a user", description = "This is for developers to check and audit or reconcile. Get all transactions for a specific user in descending order by creation date")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getTransactionsByUserId(
            @PathVariable Long userId) {
        List<Transaction> transactions = transactionService.getUserTransactions(userId);
        List<TransactionResponse> responses = transactions.stream()
                .map(this::mapToTransactionResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ResponseUtil.success(responses));
    }

    private TransactionResponse mapToTransactionResponse(Transaction transaction) {
        return TransactionResponse.builder()
                .id(transaction.getId())
                .userId(transaction.getUser().getId())
                .userName(transaction.getUser().getName())
                .transactionType(transaction.getTransactionType())
                .description(transaction.getDescription())
                .creditsAffected(transaction.getCreditsAffected())
                .amount(transaction.getAmount())
                .relatedBookingId(transaction.getRelatedBookingId())
                .relatedUserPackageId(transaction.getRelatedUserPackageId())
                .createdAt(transaction.getCreatedAt())
                .build();
    }
}
