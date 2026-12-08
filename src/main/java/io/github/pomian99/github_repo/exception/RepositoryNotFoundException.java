package io.github.pomian99.github_repo.exception;

import org.springframework.http.HttpStatus;

public class RepositoryNotFoundException extends GithubRepoException {
    public RepositoryNotFoundException(String owner, String repo) {
        super(
                String.format("Repository %s/%s not found", owner, repo),
                HttpStatus.NOT_FOUND
        );
    }
}
