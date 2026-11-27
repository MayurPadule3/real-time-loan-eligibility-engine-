package com.loanengine.application.exception;

public class InvalidLoanStatusTransitionException extends RuntimeException {

    public InvalidLoanStatusTransitionException(String message) {
        super(message);
    }
}