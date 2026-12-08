package io.github.pomian99.github_repo.client;

import feign.FeignException;
import feign.Response;
import feign.RetryableException;
import feign.codec.ErrorDecoder;

/**
 * Decides which GitHub errors are worth another attempt. Feign retries a call only when the
 * decoder returns a RetryableException. 500 and 503 are usually temporary problems on GitHub's
 * side, so they get one. Any other error would come back the same, so it is returned as it is
 * (404 stays FeignException.NotFound, which GithubRepoService translates).
 */
public class GithubErrorDecoder implements ErrorDecoder {

    @Override
    public Exception decode(String methodKey, Response response) {
        FeignException exception = FeignException.errorStatus(methodKey, response);
        return switch (response.status()) {
            // No retryAfter: the Retryer chooses the pause. retryAfter is a point in time
            // (epoch millis), not a delay, so a small number like 50L would mean "retry now".
            case 500, 503 -> new RetryableException(
                    response.status(),
                    exception.getMessage(),
                    response.request().httpMethod(),
                    exception,
                    response.request()
            );
            default -> exception;
        };
    }
}
