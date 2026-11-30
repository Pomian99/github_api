package io.github.pomian99.github_repo.exception;

import org.springframework.http.HttpStatus;

public class RepositoryNotSavedException extends GithubRepoException {
    public RepositoryNotSavedException(String owner, String repo) {
        super(
                String.format("Repository %s/%s is not saved", owner, repo),
                HttpStatus.NOT_FOUND
        );
    }
}
