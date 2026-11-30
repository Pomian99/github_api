package io.github.pomian99.github_repo.exception;

import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Every error leaves the application as a ProblemDetail. Client errors (4xx) are logged
 * as WARN without a stack trace, server errors (5xx) as ERROR with the stack trace.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(GithubRepoException.class)
    public ProblemDetail handleGithubRepo(GithubRepoException exception) {
        log.warn("Domain error: {}", exception.getMessage());
        return ProblemDetail.forStatusAndDetail(
                exception.getStatus(), exception.getMessage()
        );
    }

    // GitHub answered with an error that the service does not translate (rate limit, 5xx)
    // or could not be reached at all. A service we depend on failed, hence 502.
    @ExceptionHandler(FeignException.class)
    public ProblemDetail handleGithubApi(FeignException exception) {
        log.error("GitHub API request failed with status {}", exception.status(), exception);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                "GitHub API request failed"
        );
    }

    @Override
    protected ResponseEntity<Object> handleHttpRequestMethodNotSupported(
            HttpRequestMethodNotSupportedException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        log.warn("Method not supported: {}", exception.getMethod());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                status,
                "Method " + exception.getMethod() + " is not supported here"
        );
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleNoResourceFoundException(
            NoResourceFoundException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {
        log.warn("Route not found: {}", exception.getResourcePath());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                status,
                "No such endpoint"
        );
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    // Spring's own exceptions that end in 5xx would otherwise reach the client with their
    // internal message and leave no trace in the log.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception,
            Object body,
            HttpHeaders headers,
            HttpStatusCode statusCode,
            WebRequest request
    ) {
        if (statusCode.is5xxServerError()) {
            log.error("Unhandled exception", exception);
            body = ProblemDetail.forStatusAndDetail(statusCode, "Unknown error");
        }
        return super.handleExceptionInternal(exception, body, headers, statusCode, request);
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnknown(Exception exception) {
        log.error("Unhandled exception", exception);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Unknown error"
        );
    }
}
