package com.codigo.booking.controller;

import com.codigo.booking.dto.response.ApiResponse;
import com.codigo.booking.dto.response.CountryResponse;
import com.codigo.booking.service.CountryService;
import com.codigo.booking.util.ResponseUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/countries")
@RequiredArgsConstructor
@Tag(name = "Country", description = "Country browsing")
@SecurityRequirement(name = "Bearer Authentication")
public class CountryController {

    private final CountryService countryService;

    @GetMapping
    @Operation(summary = "List all countries", description = "Get all available countries for package and class browsing.")
    public ResponseEntity<ApiResponse<List<CountryResponse>>> getAllCountries() {
        List<CountryResponse> countries = countryService.getAllCountries();
        return ResponseEntity.ok(ResponseUtil.success(countries));
    }
}
