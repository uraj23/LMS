package com.example.hrclient.leave;

public class LeaveServerException extends RuntimeException {
    public LeaveServerException(String message) {
        super(message);
    }

    public LeaveServerException(String message, Throwable cause) {
        super(message, cause);
    }
}
