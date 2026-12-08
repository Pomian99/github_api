package io.github.pomian99.github_repo.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LocalRepositoryDetailTest {

    @Test
    void update_newDetails_overwritesAllFieldsAndKeepsId() {
        // given
        LocalRepositoryDetail repository = new LocalRepositoryDetail(
                7L,
                "owner/test-repo",
                "Old description",
                "https://github.com/owner/test-repo.git",
                10,
                Instant.parse("2020-01-01T12:00:00Z")
        );
        RepoDetail detail = new RepoDetail(
                "owner/Test-Repo",
                "Test repository",
                "https://github.com/owner/Test-Repo.git",
                100,
                Instant.parse("2021-06-15T08:30:00Z")
        );

        // when
        repository.update(detail);

        // then
        assertEquals(7L, repository.getId());
        assertEquals("owner/Test-Repo", repository.getFullName());
        assertEquals("Test repository", repository.getDescription());
        assertEquals("https://github.com/owner/Test-Repo.git", repository.getCloneUrl());
        assertEquals(100, repository.getStars());
        assertEquals(Instant.parse("2021-06-15T08:30:00Z"), repository.getCreatedAt());
    }
}
