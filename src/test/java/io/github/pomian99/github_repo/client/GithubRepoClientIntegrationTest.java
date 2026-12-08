package io.github.pomian99.github_repo.client;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import feign.FeignException;
import io.github.pomian99.github_repo.exception.GithubUnavailableException;
import io.github.pomian99.github_repo.model.GithubRepo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.wiremock.spring.ConfigureWireMock;
import org.wiremock.spring.EnableWireMock;
import org.wiremock.spring.InjectWireMock;

import java.time.Instant;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.serviceUnavailable;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(properties = {
        "spring.cloud.openfeign.client.config.github.logger-level=basic",
        "logging.level.io.github.pomian99.github_repo.client=DEBUG"
})
@EnableWireMock({
        @ConfigureWireMock(
                name = "github",
                baseUrlProperties = "spring.cloud.openfeign.client.config.github.url",
                // Response bodies are read from src/test/resources/wiremock/github/__files.
                filesUnderClasspath = "wiremock/github"
        )
})
class GithubRepoClientIntegrationTest {

    private static final String OWNER = "owner";
    private static final String REPO = "test-repo";
    private static final String GITHUB_PATH = "/repos/" + OWNER + "/" + REPO;
    private static final String TEST_REPO_BODY_FILE = "test-repo.json";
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
        github.stubFor(WireMock.get(GITHUB_PATH).willReturn(okJsonFile(TEST_REPO_BODY_FILE)));

        // when
        GithubRepo result = githubRepoClient.getRepo(OWNER, REPO);

        // then
        assertEquals(TEST_REPO, result);
        github.verify(1, getRequestedFor(urlEqualTo(GITHUB_PATH)));
    }

    @Test
    void getRepo_githubUnavailableTwice_retriesAndReturnsRepository() {
        // given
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
                .willReturn(okJsonFile(TEST_REPO_BODY_FILE)));

        // when
        GithubRepo result = githubRepoClient.getRepo(OWNER, REPO);

        // then
        assertEquals(TEST_REPO, result);
        github.verify(3, getRequestedFor(urlEqualTo(GITHUB_PATH)));
    }

    @Test
    void getRepo_githubAlwaysFailsWith500_fallsBackAfterThreeCalls() {
        // given
        github.stubFor(WireMock.get(GITHUB_PATH).willReturn(serverError()));

        // when
        assertThrows(
                GithubUnavailableException.class,
                () -> githubRepoClient.getRepo(OWNER, REPO)
        );

        // then
        github.verify(3, getRequestedFor(urlEqualTo(GITHUB_PATH)));
    }

    @Test
    void getRepo_connectionResetEveryTime_fallsBack() {
        // given
        github.stubFor(WireMock.get(GITHUB_PATH)
                .willReturn(aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)));

        // when / then
        assertThrows(
                GithubUnavailableException.class,
                () -> githubRepoClient.getRepo(OWNER, REPO)
        );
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

    private static ResponseDefinitionBuilder okJsonFile(String bodyFile) {
        return aResponse()
                .withStatus(HttpStatus.OK.value())
                .withHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .withBodyFile(bodyFile);
    }
}
