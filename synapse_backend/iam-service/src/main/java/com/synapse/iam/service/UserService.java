package com.synapse.iam.service;

import com.synapse.iam.dto.response.UserResponse;
import com.synapse.iam.entity.User;

import java.util.Optional;
import java.util.UUID;

public interface UserService {
    UserResponse getUser(UUID userId);
    UserResponse updateUser(UUID userId, String firstName, String lastName);
    void deactivateUser(UUID userId);
    Optional<UserResponse> lookupByStudentOrEmployeeId(String studentOrEmployeeId);
}
