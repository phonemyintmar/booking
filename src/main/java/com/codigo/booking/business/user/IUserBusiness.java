package com.codigo.booking.business.user;

import com.codigo.booking.database.entity.User;
import com.codigo.booking.dto.request.ChangePasswordRequest;
import com.codigo.booking.dto.request.UpdateProfileRequest;
import com.codigo.booking.dto.response.UserProfileResponse;

public interface IUserBusiness {

    Long getCurrentUserId();

    User getCurrentUser();

    UserProfileResponse getProfile(Long userId);

    UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request);

    void changePassword(Long userId, ChangePasswordRequest request);
}
