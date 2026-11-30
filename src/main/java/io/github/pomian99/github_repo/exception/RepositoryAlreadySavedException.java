package io.github.pomian99.github_repo.exception;

import org.springframework.http.HttpStatus;

public class RepositoryAlreadySavedException extends GithubRepoException {
    public RepositoryAlreadySavedException(String owner, String repo) {
        super(
                String.format("Repository %s/%s is already saved", owner, repo),
                HttpStatus.CONFLICT
        );
    }
}
