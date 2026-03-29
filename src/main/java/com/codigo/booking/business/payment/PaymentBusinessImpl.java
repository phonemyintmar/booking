package com.codigo.booking.business.payment;

import com.codigo.booking.business.user.IUserBusiness;
import com.codigo.booking.dto.request.AddPaymentCardRequest;
import com.codigo.booking.dto.response.PaymentCardResponse;
import com.codigo.booking.database.entity.PaymentCard;
import com.codigo.booking.database.entity.User;
import com.codigo.booking.exception.ResourceNotFoundException;
import com.codigo.booking.database.repository.PaymentCardRepository;
import com.codigo.booking.service.MockExternalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentBusinessImpl implements IPaymentBusiness {

    private final PaymentCardRepository paymentCardRepository;
    private final MockExternalService mockExternalService;
    private final IUserBusiness userBusiness;

    // Dr ka just a mock

    @Transactional
    public PaymentCardResponse addPaymentCard(AddPaymentCardRequest request) {
        User user = userBusiness.getCurrentUser();

        // Call mock payment gateway to validate/add card
        mockExternalService.addPaymentCard(
                request.getCardNumber(),
                request.getCardHolderName(),
                request.getExpMonth(),
                request.getExpYear());

        // Mask card number (show only last 4 digits)
        String maskedNumber = "**** **** **** " +
                request.getCardNumber().substring(request.getCardNumber().length() - 4);

        // If this is the first card or marked as default, reset other defaults
        Boolean isDefault = request.getIsDefault() != null ? request.getIsDefault() : false;
        if (isDefault || paymentCardRepository.findByUserId(user.getId()).isEmpty()) {
            isDefault = true;
            // Reset existing defaults
            paymentCardRepository.findByUserId(user.getId()).forEach(card -> {
                card.setIsDefault(false);
                paymentCardRepository.save(card);
            });
        }

        PaymentCard card = PaymentCard.builder()
                .user(user)
                .cardNumberMasked(maskedNumber)
                .cardHolderName(request.getCardHolderName())
                .cardType(request.getCardType())
                .expMonth(request.getExpMonth())
                .expYear(request.getExpYear())
                .isDefault(isDefault)
                .build();

        card = paymentCardRepository.save(card);
        log.info("Payment card added for user: {} (card ending {})",
                user.getEmail(), maskedNumber.substring(maskedNumber.length() - 4));

        return mapToPaymentCardResponse(card);
    }


    public List<PaymentCardResponse> getUserPaymentCards(Long userId) {
        return paymentCardRepository.findByUserId(userId).stream()
                .map(this::mapToPaymentCardResponse)
                .collect(Collectors.toList());
    }


    @Transactional
    public void removePaymentCard(Long userId, Long cardId) {
        PaymentCard card = paymentCardRepository.findByIdAndUserId(cardId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment card", "id", cardId));

        paymentCardRepository.delete(card);
        log.info("Payment card {} removed for user ID: {}", cardId, userId);
    }

    private PaymentCardResponse mapToPaymentCardResponse(PaymentCard card) {
        return PaymentCardResponse.builder()
                .id(card.getId())
                .cardNumberMasked(card.getCardNumberMasked())
                .cardHolderName(card.getCardHolderName())
                .cardType(card.getCardType())
                .expMonth(card.getExpMonth())
                .expYear(card.getExpYear())
                .isDefault(card.getIsDefault())
                .createdAt(card.getCreatedAt())
                .build();
    }
}