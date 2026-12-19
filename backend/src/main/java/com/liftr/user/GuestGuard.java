package com.liftr.user;

import com.liftr.common.exception.GuestNotAllowedException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Blocks the few things guests can't do: anything that emails, publishes, or needs a password. */
@Component
@RequiredArgsConstructor
public class GuestGuard {

    private final UserRepository userRepository;

    public boolean isGuest(Long userId) {
        return userRepository.findById(userId).map(User::isGuest).orElse(false);
    }

    /** @param what finishes the sentence "Save your account to ..." */
    public void requireAccount(Long userId, String what) {
        if (isGuest(userId)) {
            throw new GuestNotAllowedException("Guest mode can't " + what + ". Save your account (it's free) to do this.");
        }
    }
}
