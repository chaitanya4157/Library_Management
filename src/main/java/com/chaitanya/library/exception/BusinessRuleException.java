package com.chaitanya.library.exception;

/** Thrown when a library rule is broken (no copies left, borrow limit reached, etc.). */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
