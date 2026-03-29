package com.codigo.booking.business.classes;

import com.codigo.booking.dto.response.ClassResponse;

import java.util.List;

public interface IClassBusiness {

    List<ClassResponse> getAllUpcomingClasses();

    List<ClassResponse> getClassesByCountry(Long countryId);

    ClassResponse getClassById(Long classId);
}
