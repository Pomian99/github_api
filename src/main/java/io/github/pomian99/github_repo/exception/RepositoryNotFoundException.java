package io.github.pomian99.github_repo.exception;

public class RepositoryNotFoundException extends RuntimeException {

    public RepositoryNotFoundException(String owner, String repo) {
        super("Repository %s/%s not found".formatted(owner, repo));
    }
}
