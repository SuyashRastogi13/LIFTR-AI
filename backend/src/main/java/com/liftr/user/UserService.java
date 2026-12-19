package com.liftr.user;

import com.liftr.common.exception.BadRequestException;
import com.liftr.common.exception.NotFoundException;
import com.liftr.user.dto.ChangePasswordRequest;
import com.liftr.user.dto.DeleteAccountRequest;
import com.liftr.user.dto.MonthlyExportRequest;
import com.liftr.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public User getUser(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
    }

    @Transactional(readOnly = true)
    public UserResponse getMe(Long userId) {
        return toResponse(getUser(userId));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = getUser(userId);
        if (user.isGuest()) {
            throw new com.liftr.common.exception.GuestNotAllowedException("Guest mode can't change a password. Save your account (it's free) to do this.");
        }
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from the current one");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        // No save() needed: inside a transaction, JPA writes changes to managed entities on commit ("dirty checking").
    }

    @Transactional
    public void deleteAccount(Long userId, DeleteAccountRequest request) {
        User user = getUser(userId);
        if (user.isGuest()) {
            throw new com.liftr.common.exception.GuestNotAllowedException("Guest mode can't use this; use Leave guest mode instead. Save your account (it's free) to do this.");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadRequestException("Password is incorrect");
        }
        userRepository.deleteWithEverything(user.getId());
    }

    @Transactional
    public UserResponse setMonthlyExport(Long userId, MonthlyExportRequest request) {
        User user = getUser(userId);
        if (user.isGuest()) {
            throw new com.liftr.common.exception.GuestNotAllowedException("Guest mode can't receive emails. Save your account (it's free) to do this.");
        }
        user.setMonthlyExport(request.enabled());
        return toResponse(user);
    }

    public UserResponse toResponse(User user) {
        boolean completed = user.getId() != null && profileRepository.existsByUserId(user.getId());
        return UserResponse.from(user, completed);
    }
}
