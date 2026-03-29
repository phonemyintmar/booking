package com.codigo.booking.service;

import com.codigo.booking.database.entity.Transaction;
import com.codigo.booking.database.entity.User;
import com.codigo.booking.database.repository.TransactionRepository;
import com.codigo.booking.database.repository.UserRepository;
import com.codigo.booking.enums.TransactionType;
import com.codigo.booking.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    @Transactional
    public void recordTransaction(
            User user,
            TransactionType transactionType,
            String description,
            Integer creditsAffected,
            BigDecimal amount,
            Long relatedBookingId,
            Long relatedUserPackageId
    ) {
        Transaction transaction = Transaction.builder()
                .user(user)
                .transactionType(transactionType)
                .description(description)
                .creditsAffected(creditsAffected)
                .amount(amount)
                .relatedBookingId(relatedBookingId)
                .relatedUserPackageId(relatedUserPackageId)
                .build();

        transactionRepository.save(transaction);
        log.info("Transaction recorded: user={}, type={}, credits={}, amount={}",
                user.getEmail(), transactionType, creditsAffected, amount);
    }


    @Transactional
    public void recordTransaction(
            User user,
            TransactionType transactionType,
            String description,
            Integer creditsAffected
    ) {
        recordTransaction(user, transactionType, description, creditsAffected, null, null, null);
    }


    @Transactional
    public void recordTransaction(
            User user,
            TransactionType transactionType,
            String description,
            BigDecimal amount
    ) {
        recordTransaction(user, transactionType, description, null, amount, null, null);
    }


    @Transactional(readOnly = true)
    public List<Transaction> getUserTransactions(Long userId) {
        userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return transactionRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }


    @Transactional(readOnly = true)
    public Transaction getTransactionById(Long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", "id", id));
    }
}
