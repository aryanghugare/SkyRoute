package com.aryan.skyroute.user.service;

import com.aryan.skyroute.common.dto.PageResponse;
import com.aryan.skyroute.common.dto.UserResponse;
import com.aryan.skyroute.common.exception.ResourceNotFoundException;
import com.aryan.skyroute.user.dto.UpdateProfileRequest;
import com.aryan.skyroute.user.model.User;
import com.aryan.skyroute.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository users;

    public UserResponse get(Long id) {
        return toResponse(find(id));
    }

    public PageResponse<UserResponse> list(int page, int size) {
        return PageResponse.from(users.findAll(PageRequest.of(page, size, Sort.by("id").descending())),
                UserService::toResponse);
    }

    @Transactional
    public UserResponse updateProfile(Long id, UpdateProfileRequest request) {
        User user = find(id);
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone());
        return toResponse(user);
    }

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found with id " + id));
    }

    static UserResponse toResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole())
                .lastLoginAt(user.getLastLoginAt())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
