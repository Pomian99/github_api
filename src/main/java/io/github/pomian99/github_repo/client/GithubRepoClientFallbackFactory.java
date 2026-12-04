package io.github.pomian99.github_repo.client;

import feign.FeignException;
import io.github.pomian99.github_repo.exception.GithubUnavailableException;
import io.github.pomian99.github_repo.model.GithubRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Runs when a GithubRepoClient call fails, after the Retryer has given up. The circuit breaker
 * sends every failure here, a missing repository included. That one is not a GitHub outage,
 * so 404 is thrown on unchanged and GithubRepoService still translates it. Anything else means
 * GitHub is unavailable.
 */
@Component
@Slf4j
public class GithubRepoClientFallbackFactory implements FallbackFactory<GithubRepoClient> {

    @Override
    public GithubRepoClient create(Throwable cause) {
        return new GithubRepoClient() {
            @Override
            public GithubRepo getRepo(String owner, String repo) {
                if (cause instanceof FeignException.NotFound notFound) {
                    throw notFound;
                }
                // GlobalExceptionHandler logs domain errors without a stack trace,
                // so the cause is logged here.
                log.error("[Fallback] GitHub unavailable for repository {}/{}", owner, repo, cause);
                throw new GithubUnavailableException(owner, repo);
            }
        };
    }
}
