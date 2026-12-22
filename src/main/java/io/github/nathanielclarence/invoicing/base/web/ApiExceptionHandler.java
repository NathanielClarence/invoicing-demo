package io.github.nathanielclarence.invoicing.base.web;

import io.github.nathanielclarence.invoicing.base.exceptions.ConflictException;
import io.github.nathanielclarence.invoicing.base.exceptions.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns the shared exception types into Problem Details (RFC 9457) for every module's controllers.
 * Validation errors and other Spring MVC errors are handled by Spring Boot
 * ({@code spring.mvc.problemdetails.enabled}).
 */
@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler
    ProblemDetail notFound(NotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail conflict(ConflictException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}
