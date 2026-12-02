package io.github.pomian99.github_repo.client;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import feign.FeignException;
import feign.RetryableException;
import io.github.pomian99.github_repo.model.GithubRepo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

import java.time.Instant;

import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.serviceUnavailable;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The real Feign client with GithubClientConfig (error decoder and retryer) against WireMock,
 * which plays GitHub: an HTTP server on a random port that answers as each test tells it and
 * records every request, so the test can check how many times Feign called it.
 * How the application turns the client's exceptions into responses is GithubRepoControllerTest's job.
 */
@SpringBootTest(properties = {
        // Feign prints every attempt and "---> RETRYING" in the test output.
        "spring.cloud.openfeign.client.config.github.logger-level=basic",
        "logging.level.io.github.pomian99.github_repo.client=DEBUG"
})
@EnableWireMock({
        @ConfigureWireMock(
                name = "github",
                baseUrlProperties = "spring.cloud.openfeign.client.config.github.url"
        )
})
class GithubRepoClientIntegrationTest {

    private static final String OWNER = "owner";
    private static final String REPO = "test-repo";
    private static final String GITHUB_PATH = "/repos/" + OWNER + "/" + REPO;
    private static final String TEST_REPO_JSON = """
            {
              "full_name": "owner/test-repo",
              "description": "Test repository",
              "clone_url": "https://github.com/owner/test-repo.git",
              "stargazers_count": 100,
              "created_at": "2020-01-01T12:00:00Z"
            }
            """;
    private static final GithubRepo TEST_REPO = new GithubRepo(
            "owner/test-repo",
            "Test repository",
            "https://github.com/owner/test-repo.git",
            100,
            Instant.parse("2020-01-01T12:00:00Z")
    );

    @InjectWireMock("github")
    WireMockServer github;

    @Autowired
    GithubRepoClient githubRepoClient;

    @Test
    void getRepo_githubAnswers_returnsRepositoryAfterOneCall() {
        // given
        github.stubFor(WireMock.get(GITHUB_PATH).willReturn(okJson(TEST_REPO_JSON)));

        // when
        GithubRepo result = githubRepoClient.getRepo(OWNER, REPO);

        // then
        assertEquals(TEST_REPO, result);
        github.verify(1, getRequestedFor(urlEqualTo(GITHUB_PATH)));
    }

    @Test
    void getRepo_githubUnavailableTwice_retriesAndReturnsRepository() {
        // given: a scenario has a state that every matched call can move on,
        // so the same request gets 503, then 503 again, then 200
        github.stubFor(WireMock.get(GITHUB_PATH)
                .inScenario("GitHub recovers")
                .whenScenarioStateIs(Scenario.STARTED)
                .willReturn(serviceUnavailable())
                .willSetStateTo("second call"));
        github.stubFor(WireMock.get(GITHUB_PATH)
                .inScenario("GitHub recovers")
                .whenScenarioStateIs("second call")
                .willReturn(serviceUnavailable())
                .willSetStateTo("third call"));
        github.stubFor(WireMock.get(GITHUB_PATH)
                .inScenario("GitHub recovers")
                .whenScenarioStateIs("third call")
                .willReturn(okJson(TEST_REPO_JSON)));

        // when
        GithubRepo result = githubRepoClient.getRepo(OWNER, REPO);

        // then
        assertEquals(TEST_REPO, result);
        github.verify(3, getRequestedFor(urlEqualTo(GITHUB_PATH)));
    }

    @Test
    void getRepo_githubAlwaysFailsWith500_throwsAfterThreeCalls() {
        // given
        github.stubFor(WireMock.get(GITHUB_PATH).willReturn(serverError()));

        // when
        RetryableException exception = assertThrows(
                RetryableException.class,
                () -> githubRepoClient.getRepo(OWNER, REPO)
        );

        // then: GithubClientConfig allows 3 calls in total, then the last error is thrown
        assertEquals(500, exception.status());
        github.verify(3, getRequestedFor(urlEqualTo(GITHUB_PATH)));
    }

    @Test
    void getRepo_notFoundOnGithub_throwsNotFoundWithoutRetry() {
        // given
        github.stubFor(WireMock.get(GITHUB_PATH).willReturn(notFound()));

        // when
        assertThrows(
                FeignException.NotFound.class,
                () -> githubRepoClient.getRepo(OWNER, REPO)
        );

        // then
        github.verify(1, getRequestedFor(urlEqualTo(GITHUB_PATH)));
    }
}
