package com.codigo.booking.scheduler;

import com.codigo.booking.database.entity.UserPackage;
import com.codigo.booking.enums.PackageStatus;
import com.codigo.booking.database.repository.UserPackageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Quartz Job: Runs every hour.
 *
 * Finds user packages that have expired (expires_at < now, status ACTIVE)
 * and updates their status to EXPIRED.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PackageExpiryJob implements Job {

    private final UserPackageRepository userPackageRepository;

    @Override
    @Transactional
    public void execute(JobExecutionContext context) throws JobExecutionException {
        log.debug("PackageExpiryJob: Checking for expired packages...");

        LocalDateTime now = LocalDateTime.now();
        List<UserPackage> expiredPackages = userPackageRepository.findExpiredActivePackages(now);

        if (expiredPackages.isEmpty()) {
            return;
        }

        log.info("PackageExpiryJob: Found {} expired packages to update", expiredPackages.size());

        for (UserPackage userPackage : expiredPackages) {
            try {
                userPackage.setStatus(PackageStatus.EXPIRED);
                userPackageRepository.save(userPackage);
                log.info("PackageExpiryJob: Expired package {} for user {} " +
                                "(remaining credits: {}, expired at: {})",
                        userPackage.getId(),
                        userPackage.getUser().getEmail(),
                        userPackage.getRemainingCredits(),
                        userPackage.getExpiresAt());
            } catch (Exception e) {
                log.error("PackageExpiryJob: Error expiring package {}: {}",
                        userPackage.getId(), e.getMessage(), e);
            }
        }

        log.info("PackageExpiryJob: Updated {} packages to EXPIRED status", expiredPackages.size());
    }
}
