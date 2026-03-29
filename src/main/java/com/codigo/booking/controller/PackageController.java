package com.codigo.booking.controller;

import com.codigo.booking.business.packages.IPackageBusiness;
import com.codigo.booking.business.user.IUserBusiness;
import com.codigo.booking.dto.request.PurchasePackageRequest;
import com.codigo.booking.dto.response.ApiResponse;
import com.codigo.booking.dto.response.PackageResponse;
import com.codigo.booking.dto.response.UserPackageResponse;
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
@RequestMapping("/api/v1/packages")
@RequiredArgsConstructor
@Tag(name = "Package", description = "Credit package management and purchasing")
@SecurityRequirement(name = "Bearer Authentication")
public class PackageController {

        private final IPackageBusiness packageBusiness;
        private final IUserBusiness userBusiness;

        @GetMapping
        @Operation(summary = "List all available packages", description = "Get all active credit packages available for purchase.")
        public ResponseEntity<ApiResponse<List<PackageResponse>>> getAllPackages() {
                List<PackageResponse> packages = packageBusiness.getAllPackages();
                return ResponseEntity.ok(ResponseUtil.success(packages));
        }

        @GetMapping("/country/{countryId}")
        @Operation(summary = "List packages by country", description = "Get available packages for a specific country.")
        public ResponseEntity<ApiResponse<List<PackageResponse>>> getPackagesByCountry(
                        @PathVariable Long countryId) {
                List<PackageResponse> packages = packageBusiness.getPackagesByCountry(countryId);
                return ResponseEntity.ok(ResponseUtil.success(packages));
        }

        @GetMapping("/{packageId}")
        @Operation(summary = "Get package details", description = "Get detailed information about a specific credit package")
        public ResponseEntity<ApiResponse<PackageResponse>> getPackageById(@PathVariable Long packageId) {
                PackageResponse response = packageBusiness.getPackageById(packageId);
                return ResponseEntity.ok(ResponseUtil.success(response));
        }

        @PostMapping("/purchase")
        @Operation(summary = "Purchase a package", description = "Purchase a credit package using a payment card. (Need to add a payment card from paymentcard api).  It is mocked and easy")
        public ResponseEntity<ApiResponse<UserPackageResponse>> purchasePackage(
                        @Valid @RequestBody PurchasePackageRequest request) {
                UserPackageResponse response = packageBusiness.purchasePackage(request);
                return ResponseEntity.status(HttpStatus.CREATED)
                                .body(ResponseUtil.success("Package purchased successfully", response));
        }

        @GetMapping("/my-packages")
        @Operation(summary = "Get my packages", description = "Get the current user's purchased packages with remaining credits and status.")
        public ResponseEntity<ApiResponse<List<UserPackageResponse>>> getMyPackages() {
                Long userId = userBusiness.getCurrentUserId();
                List<UserPackageResponse> packages = packageBusiness.getUserPackages(userId);
                return ResponseEntity.ok(ResponseUtil.success(packages));
        }
}
