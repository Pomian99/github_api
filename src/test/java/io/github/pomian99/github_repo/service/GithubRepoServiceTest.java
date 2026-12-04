package io.github.pomian99.github_repo.service;

import feign.FeignException;
import feign.Request;
import io.github.pomian99.github_repo.client.GithubRepoClient;
import io.github.pomian99.github_repo.exception.GithubUnavailableException;
import io.github.pomian99.github_repo.exception.RepositoryNotFoundException;
import io.github.pomian99.github_repo.model.GithubRepo;
import io.github.pomian99.github_repo.model.RepoDetail;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GithubRepoServiceTest {

    private static final String OWNER = "owner";
    private static final String REPO = "test-repo";
    private static final Instant CREATED_AT = Instant.parse("2020-01-01T12:00:00Z");

    @Mock
    GithubRepoClient githubRepoClient;

    @InjectMocks
    GithubRepoService githubRepoService;

    @Test
    void getRepoDetail_foundOnGithub_returnsDetails() {
        // given
        when(githubRepoClient.getRepo(OWNER, REPO)).thenReturn(new GithubRepo(
                "owner/test-repo",
                "Test repository",
                "https://github.com/owner/test-repo.git",
                100,
                CREATED_AT
        ));

        // when
        RepoDetail result = githubRepoService.getRepoDetail(OWNER, REPO);

        // then
        assertEquals("owner/test-repo", result.fullName());
        assertEquals("Test repository", result.description());
        assertEquals("https://github.com/owner/test-repo.git", result.cloneUrl());
        assertEquals(100, result.stars());
        assertEquals(CREATED_AT, result.createdAt());
    }

    @Test
    void getRepoDetail_notFoundOnGithub_throwsRepositoryNotFound() {
        // given
        when(githubRepoClient.getRepo(OWNER, REPO)).thenThrow(new FeignException.NotFound(
                "Not Found", githubRequest(), null, null
        ));

        // when
        RepositoryNotFoundException exception = assertThrows(
                RepositoryNotFoundException.class,
                () -> githubRepoService.getRepoDetail(OWNER, REPO)
        );

        // then
        assertEquals("Repository owner/test-repo not found", exception.getMessage());
    }

    @Test
    void getRepoDetail_githubUnavailable_throwsSameException() {
        // given
        GithubUnavailableException unavailable = new GithubUnavailableException(OWNER, REPO);
        when(githubRepoClient.getRepo(OWNER, REPO)).thenThrow(unavailable);

        // when
        GithubUnavailableException exception = assertThrows(
                GithubUnavailableException.class,
                () -> githubRepoService.getRepoDetail(OWNER, REPO)
        );

        // then
        assertSame(unavailable, exception);
    }

    private static Request githubRequest() {
        return Request.create(
                Request.HttpMethod.GET,
                "https://api.github.com/repos/owner/test-repo",
                Map.of(),
                null,
                StandardCharsets.UTF_8,
                null
        );
    }
}
