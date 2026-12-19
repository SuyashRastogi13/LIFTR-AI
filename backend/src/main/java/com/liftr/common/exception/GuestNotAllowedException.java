package com.liftr.common.exception;

/** 403 for things a guest-mode account can't do until it is saved as a real account. */
public class GuestNotAllowedException extends RuntimeException {
    public GuestNotAllowedException(String message) {
        super(message);
    }
}
