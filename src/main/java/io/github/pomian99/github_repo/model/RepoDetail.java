package io.github.pomian99.github_repo.model;

import java.time.Instant;

public record RepoDetail(
        String fullName,
        String description,
        String cloneUrl,
        int stars,
        Instant createdAt
) {

    public static RepoDetail from(GithubRepo repo) {
        return new RepoDetail(
                repo.fullName(),
                repo.description(),
                repo.cloneUrl(),
                repo.stargazersCount(),
                repo.createdAt()
        );
    }
}
