package com.codigo.booking.business.packages;

import com.codigo.booking.dto.request.PurchasePackageRequest;
import com.codigo.booking.dto.response.PackageResponse;
import com.codigo.booking.dto.response.UserPackageResponse;

import java.util.List;

public interface IPackageBusiness {

    List<PackageResponse> getAllPackages();

    List<PackageResponse> getPackagesByCountry(Long countryId);

    PackageResponse getPackageById(Long packageId);

    UserPackageResponse purchasePackage(PurchasePackageRequest request);

    List<UserPackageResponse> getUserPackages(Long userId);
}
