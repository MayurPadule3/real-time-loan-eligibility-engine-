package com.loanengine.application.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // =====================================================
    // 404 - Resource Not Found
    // =====================================================

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleResourceNotFound(
            ResourceNotFoundException exception) {

        ProblemDetail problemDetail =
                ProblemDetail.forStatusAndDetail(
                        HttpStatus.NOT_FOUND,
                        exception.getMessage()
                );

        problemDetail.setTitle("Resource Not Found");

        return problemDetail;
    }

    // =====================================================
    // 409 - Duplicate Resource
    // =====================================================

    @ExceptionHandler(DuplicateResourceException.class)
    public ProblemDetail handleDuplicateResource(
            DuplicateResourceException exception) {

        ProblemDetail problemDetail =
                ProblemDetail.forStatusAndDetail(
                        HttpStatus.CONFLICT,
                        exception.getMessage()
                );

        problemDetail.setTitle("Duplicate Resource");

        return problemDetail;
    }

    // =====================================================
    // 400 - Invalid Loan Status Transition
    // =====================================================

    @ExceptionHandler(InvalidLoanStatusTransitionException.class)
    public ProblemDetail handleInvalidLoanStatusTransition(
            InvalidLoanStatusTransitionException exception) {

        ProblemDetail problemDetail =
                ProblemDetail.forStatusAndDetail(
                        HttpStatus.BAD_REQUEST,
                        exception.getMessage()
                );

        problemDetail.setTitle("Invalid Loan Status Transition");

        return problemDetail;
    }

    // =====================================================
    // 400 - Validation Errors
    // =====================================================

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationErrors(
            MethodArgumentNotValidException exception) {

        ProblemDetail problemDetail =
                ProblemDetail.forStatusAndDetail(
                        HttpStatus.BAD_REQUEST,
                        "Request validation failed"
                );

        problemDetail.setTitle("Validation Failed");

        Map<String, String> validationErrors = new HashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        validationErrors.put(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        problemDetail.setProperty("errors", validationErrors);

        return problemDetail;
    }

    // =====================================================
    // 400 - Invalid Registration Request
    // =====================================================

    @ExceptionHandler(InvalidRegistrationException.class)
    public ProblemDetail handleInvalidRegistration(InvalidRegistrationException exception) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                exception.getMessage()
        );
        problemDetail.setTitle("Registration Failed");
        return problemDetail;
    }

    // =====================================================
    // 409 - Email Already Registered
    // =====================================================

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    public ProblemDetail handleEmailAlreadyRegistered(
            EmailAlreadyRegisteredException exception) {

        ProblemDetail problemDetail =
                ProblemDetail.forStatusAndDetail(
                        HttpStatus.CONFLICT,
                        exception.getMessage()
                );

        problemDetail.setTitle("Email Already Registered");

        return problemDetail;
    }

    // =====================================================
    // 401 - Authentication Failure
    // =====================================================

    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthenticationException(
            AuthenticationException exception) {

        ProblemDetail problemDetail =
                ProblemDetail.forStatusAndDetail(
                        HttpStatus.UNAUTHORIZED,
                        "Invalid email or password"
                );

        problemDetail.setTitle("Unauthorized");

        return problemDetail;
    }

    // =====================================================
    // 403 - Authorization Failure
    // =====================================================

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDeniedException(
            AccessDeniedException exception) {

        ProblemDetail problemDetail =
                ProblemDetail.forStatusAndDetail(
                        HttpStatus.FORBIDDEN,
                        "You do not have permission to access this resource"
                );

        problemDetail.setTitle("Forbidden");

        return problemDetail;
    }

    // =====================================================
    // 500 - Unexpected Exception
    // TEMPORARY DEBUGGING: prints actual exception
    // =====================================================

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGenericException(
            Exception exception) {

        // TEMPORARY: print actual exception in console
        System.err.println("========================================");
        System.err.println("UNEXPECTED APPLICATION EXCEPTION");
        System.err.println("========================================");

        exception.printStackTrace();

        ProblemDetail problemDetail =
                ProblemDetail.forStatusAndDetail(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "An unexpected error occurred"
                );

        problemDetail.setTitle("Internal Server Error");

        return problemDetail;
    }
}