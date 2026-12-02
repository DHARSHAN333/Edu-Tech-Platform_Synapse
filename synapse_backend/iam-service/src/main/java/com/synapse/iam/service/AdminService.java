package com.synapse.iam.service;

import com.synapse.iam.dto.request.CreateUserRequest;
import com.synapse.iam.dto.response.UserResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

public interface AdminService {
    Map<String, Object> bulkOnboardUsers(MultipartFile file);
    UserResponse createUser(CreateUserRequest request, java.util.UUID adminId);
    List<UserResponse> getAllUsers();
    long countStudents();
    void deleteUser(java.util.UUID userId, java.util.UUID adminId);
    void reactivateUser(java.util.UUID userId, java.util.UUID adminId);
}
