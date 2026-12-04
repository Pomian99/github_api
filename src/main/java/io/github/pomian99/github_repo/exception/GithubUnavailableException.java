package io.github.pomian99.github_repo.exception;

import org.springframework.http.HttpStatus;


public class GithubUnavailableException extends GithubRepoException {
    public GithubUnavailableException(String owner, String repo) {
        super(
                String.format("GitHub is temporarily unavailable, cannot fetch repository %s/%s", owner, repo),
                HttpStatus.SERVICE_UNAVAILABLE
        );
    }
}
