package com.studybuddy.util;

/** Unchecked wrapper for SQL errors so the service layer stays free of try/catch noise. */
public class DataAccessException extends RuntimeException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
