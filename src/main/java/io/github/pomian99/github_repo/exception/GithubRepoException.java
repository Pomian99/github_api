package io.github.pomian99.github_repo.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Base class of the application's domain errors. Each subclass says which HTTP status
 * the client gets, so GlobalExceptionHandler needs only one handler for all of them.
 */
@Getter
public abstract class GithubRepoException extends RuntimeException {
    private final HttpStatus status;

    protected GithubRepoException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }
}
