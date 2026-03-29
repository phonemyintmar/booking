package com.codigo.booking.controller;

import com.codigo.booking.business.classes.IClassBusiness;
import com.codigo.booking.dto.response.ApiResponse;
import com.codigo.booking.dto.response.ClassResponse;
import com.codigo.booking.util.ResponseUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/classes")
@RequiredArgsConstructor
@Tag(name = "Class Schedule", description = "Class schedule browsing")
@SecurityRequirement(name = "Bearer Authentication")
public class ClassController {

        private final IClassBusiness classBusiness;

        @GetMapping
        @Operation(summary = "List all upcoming classes", description = "Get all upcoming class schedules across all countries.")
        public ResponseEntity<ApiResponse<List<ClassResponse>>> getAllClasses() {
                List<ClassResponse> classes = classBusiness.getAllUpcomingClasses();
                return ResponseEntity.ok(ResponseUtil.success(classes));
        }

        @GetMapping("/country/{countryId}")
        @Operation(summary = "List classes by country", description = "Get upcoming class schedules for a specific country.")
        public ResponseEntity<ApiResponse<List<ClassResponse>>> getClassesByCountry(
                        @PathVariable Long countryId) {
                List<ClassResponse> classes = classBusiness.getClassesByCountry(countryId);
                return ResponseEntity.ok(ResponseUtil.success(classes));
        }

        @GetMapping("/{classId}")
        @Operation(summary = "Get class details", description = "Get detailed information about a specific class including booked and waitlist counts")
        public ResponseEntity<ApiResponse<ClassResponse>> getClassById(@PathVariable Long classId) {
                ClassResponse response = classBusiness.getClassById(classId);
                return ResponseEntity.ok(ResponseUtil.success(response));
        }
}
