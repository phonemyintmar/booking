package com.codigo.booking.service;

import com.codigo.booking.exception.PaymentFailedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;


@Slf4j
@Service
public class MockExternalService {

    public boolean addPaymentCard(String cardNumber, String cardHolderName,
                                  int expMonth, int expYear) {
        try {
            log.info("Mock: Adding payment card for holder '{}', card ending in '{}'",
                    cardHolderName, cardNumber.substring(cardNumber.length() - 4));
            // Simulate processing time
            Thread.sleep(100);
            // Mock success
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PaymentFailedException("Payment card addition failed due to system error");
        } catch (Exception e) {
            log.error("Mock: Failed to add payment card: {}", e.getMessage());
            throw new PaymentFailedException("Failed to add payment card: " + e.getMessage());
        }
    }

    public String paymentCharge(Long cardId, BigDecimal amount,
                                String currency, String description) {
        try {
            log.info("Mock: Charging {} {} from card ID {} for: {}",
                    amount, currency, cardId, description);
            // Simulate processing time
            Thread.sleep(200);
            // Generate mock transaction ID
            String transactionId = "TXN_" + System.currentTimeMillis();
            log.info("Mock: Payment successful. Transaction ID: {}", transactionId);
            return transactionId;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PaymentFailedException("Payment charge failed due to system error");
        } catch (Exception e) {
            log.error("Mock: Payment charge failed: {}", e.getMessage());
            throw new PaymentFailedException("Payment charge failed: " + e.getMessage());
        }
    }

    public boolean sendVerifyEmail(String email, String token) {
        try {
            log.info("Mock: Sending verification email to '{}' with token '{}'", email, token);
            // Simulate email sending delay
            Thread.sleep(100);
            log.info("Mock: Verification email sent successfully to '{}'", email);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Mock: Failed to send verification email to '{}'", email);
            return false;
        } catch (Exception e) {
            log.error("Mock: Error sending verification email: {}", e.getMessage());
            return false;
        }
    }

    public boolean sendPasswordResetEmail(String email, String token) {
        try {
            log.info("Mock: Sending password reset email to '{}' with token '{}'", email, token);
            Thread.sleep(100);
            log.info("Mock: Password reset email sent successfully to '{}'", email);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Mock: Failed to send password reset email to '{}'", email);
            return false;
        } catch (Exception e) {
            log.error("Mock: Error sending password reset email: {}", e.getMessage());
            return false;
        }
    }
}
