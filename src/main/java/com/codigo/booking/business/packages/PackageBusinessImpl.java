package com.codigo.booking.business.packages;

import com.codigo.booking.business.user.IUserBusiness;
import com.codigo.booking.database.entity.Pack;
import com.codigo.booking.dto.request.PurchasePackageRequest;
import com.codigo.booking.dto.response.PackageResponse;
import com.codigo.booking.dto.response.UserPackageResponse;
import com.codigo.booking.database.entity.PaymentCard;
import com.codigo.booking.database.entity.User;
import com.codigo.booking.database.entity.UserPackage;
import com.codigo.booking.enums.PackageStatus;
import com.codigo.booking.enums.TransactionType;
import com.codigo.booking.exception.ResourceNotFoundException;
import com.codigo.booking.database.repository.PackageRepository;
import com.codigo.booking.database.repository.PaymentCardRepository;
import com.codigo.booking.database.repository.UserPackageRepository;
import com.codigo.booking.service.MockExternalService;
import com.codigo.booking.service.TransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PackageBusinessImpl implements IPackageBusiness {

    private final PackageRepository packageRepository;
    private final UserPackageRepository userPackageRepository;
    private final PaymentCardRepository paymentCardRepository;
    private final MockExternalService mockExternalService;
    private final IUserBusiness userBusiness;
    private final TransactionService transactionService;

    @Override
    public List<PackageResponse> getAllPackages() {
        return packageRepository.findAllByActiveTrue()
                .stream()
                .map(this::mapToPackageResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<PackageResponse> getPackagesByCountry(Long countryId) {
        return packageRepository.findByCountryIdAndActiveTrue(countryId)
                .stream()
                .map(this::mapToPackageResponse)
                .collect(Collectors.toList());
    }

    @Override
    public PackageResponse getPackageById(Long packageId) {
        Pack pack = packageRepository.findById(packageId)
                .orElseThrow(() -> new ResourceNotFoundException("Package", "id", packageId));
        return mapToPackageResponse(pack);
    }

    @Override
    @Transactional
    public UserPackageResponse purchasePackage(PurchasePackageRequest request) {
        User user = userBusiness.getCurrentUser();

        // Find the package
        Pack creditPack = packageRepository.findById(request.getPackageId())
                .orElseThrow(() -> new ResourceNotFoundException("Package", "id", request.getPackageId()));

        if (!creditPack.getActive()) {
            throw new ResourceNotFoundException("Package is not available for purchase");
        }

        // Find the payment card
        PaymentCard paymentCard = paymentCardRepository.findByIdAndUserId(
                request.getPaymentCardId(), user.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment card", "id", request.getPaymentCardId()));
        // actually should get the default payment card if the request payment card is
        // not found as fallback,
        // but this is just a mock soo.. we skip for now

        // Charge payment (mock)
        String transactionId = mockExternalService.paymentCharge(
                paymentCard.getId(),
                creditPack.getPrice(),
                creditPack.getCurrency(),
                "Purchase of " + creditPack.getName());

        // Create user package
        LocalDateTime now = LocalDateTime.now();
        UserPackage userPackage = UserPackage.builder()
                .user(user)
                .creditPack(creditPack)
                .remainingCredits(creditPack.getCredits())
                .purchasedAt(now)
                .expiresAt(now.plusDays(creditPack.getValidityDays()))
                .status(PackageStatus.ACTIVE)
                .transactionId(transactionId)
                .build();

        userPackage = userPackageRepository.save(userPackage);

        log.info("User {} purchased package '{}' with {} credits. Transaction: {}",
                user.getEmail(), creditPack.getName(),
                creditPack.getCredits(), transactionId);

        // Record transaction
        transactionService.recordTransaction(
                user,
                TransactionType.PACKAGE_PURCHASED,
                "Purchased package: " + creditPack.getName() + " (" + creditPack.getCredits() + " credits)",
                creditPack.getCredits(),
                creditPack.getPrice(),
                null,
                userPackage.getId());

        return mapToUserPackageResponse(userPackage);
    }

    @Override
    public List<UserPackageResponse> getUserPackages(Long userId) {
        List<UserPackage> packages = userPackageRepository.findByUserId(userId);

        // Auto-update expired packages
        LocalDateTime now = LocalDateTime.now();
        packages.forEach(up -> {
            if (up.getStatus() == PackageStatus.ACTIVE && up.getExpiresAt().isBefore(now)) {
                up.setStatus(PackageStatus.EXPIRED);
                userPackageRepository.save(up);
            }
        });

        return packages.stream()
                .map(this::mapToUserPackageResponse)
                .collect(Collectors.toList());
    }

    private PackageResponse mapToPackageResponse(Pack cp) {
        return PackageResponse.builder()
                .id(cp.getId())
                .name(cp.getName())
                .countryId(cp.getCountry().getId())
                .countryName(cp.getCountry().getName())
                .countryCode(cp.getCountry().getCode())
                .credits(cp.getCredits())
                .price(cp.getPrice())
                .currency(cp.getCurrency())
                .validityDays(cp.getValidityDays())
                .build();
    }

    private UserPackageResponse mapToUserPackageResponse(UserPackage up) {
        return UserPackageResponse.builder()
                .id(up.getId())
                .packageName(up.getCreditPack().getName())
                .countryName(up.getCreditPack().getCountry().getName())
                .countryCode(up.getCreditPack().getCountry().getCode())
                .totalCredits(up.getCreditPack().getCredits())
                .remainingCredits(up.getRemainingCredits())
                .status(up.getStatus().name())
                .purchasedAt(up.getPurchasedAt())
                .expiresAt(up.getExpiresAt())
                .transactionId(up.getTransactionId())
                .build();
    }
}
