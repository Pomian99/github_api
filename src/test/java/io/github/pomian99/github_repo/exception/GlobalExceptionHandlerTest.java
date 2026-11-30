package io.github.pomian99.github_repo.exception;

import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleGithubRepo_repositoryNotFound_returnsNotFoundWithMessage() {
        // given
        RepositoryNotFoundException exception = new RepositoryNotFoundException("octocat", "missing");

        // when
        ProblemDetail problem = handler.handleGithubRepo(exception);

        // then
        assertEquals(404, problem.getStatus());
        assertEquals("Repository octocat/missing not found", problem.getDetail());
    }

    @Test
    void handleGithubApi_githubUnavailable_returnsBadGateway() {
        // given
        FeignException exception = new FeignException.ServiceUnavailable(
                "GitHub is down", githubRequest(), null, null
        );

        // when
        ProblemDetail problem = handler.handleGithubApi(exception);

        // then
        assertEquals(502, problem.getStatus());
        assertEquals("GitHub API request failed", problem.getDetail());
    }

    @Test
    void handleUnknown_unexpectedException_hidesItsMessage() {
        // given
        IllegalStateException exception = new IllegalStateException("internal details");

        // when
        ProblemDetail problem = handler.handleUnknown(exception);

        // then
        assertEquals(500, problem.getStatus());
        assertEquals("Unknown error", problem.getDetail());
    }

    private static Request githubRequest() {
        return Request.create(
                Request.HttpMethod.GET,
                "https://api.github.com/repos/octocat/hello-world",
                Map.of(),
                null,
                StandardCharsets.UTF_8,
                null
        );
    }
}
