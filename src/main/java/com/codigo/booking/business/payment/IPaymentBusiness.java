package com.codigo.booking.business.payment;

import com.codigo.booking.dto.request.AddPaymentCardRequest;
import com.codigo.booking.dto.response.PaymentCardResponse;

import java.util.List;

public interface IPaymentBusiness {

    PaymentCardResponse addPaymentCard(AddPaymentCardRequest request);

    List<PaymentCardResponse> getUserPaymentCards(Long userId);

    void removePaymentCard(Long userId, Long cardId);
}
