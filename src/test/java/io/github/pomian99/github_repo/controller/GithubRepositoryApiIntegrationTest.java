package io.github.pomian99.github_repo.controller;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.serviceUnavailable;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * GET /repositories/{owner}/{repository-name} with the real Feign client, retries included.
 * WireMock plays GitHub: an HTTP server on a random port that answers as each test tells it
 * and records every request, so the test can check how many times Feign called it.
 */
@SpringBootTest(properties = {
        // Feign prints every attempt and "---> RETRYING" in the test output.
        "spring.cloud.openfeign.client.config.github.logger-level=basic",
        "logging.level.io.github.pomian99.github_repo.client=DEBUG"
})
@AutoConfigureMockMvc
class GithubRepositoryApiIntegrationTest {

    private static final String GITHUB_PATH = "/repos/octocat/hello-world";
    private static final String HELLO_WORLD_JSON = """
            {
              "full_name": "octocat/Hello-World",
              "description": "My first repository on GitHub!",
              "clone_url": "https://github.com/octocat/Hello-World.git",
              "stargazers_count": 3200,
              "created_at": "2011-01-26T19:01:12Z"
            }
            """;

    // static: one server for the whole class, started before the Spring context.
    // Stubs and recorded requests are cleared before every test.
    @RegisterExtension
    static WireMockExtension github = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    // Points GithubRepoClient at WireMock instead of https://api.github.com.
    @DynamicPropertySource
    static void githubUrl(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.openfeign.client.config.github.url", github::baseUrl);
    }

    @Autowired
    MockMvc mockMvc;

    @Test
    void getRepository_githubUnavailableTwice_retriesAndReturnsRepository() throws Exception {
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
                .willReturn(okJson(HELLO_WORLD_JSON)));

        // when
        var result = mockMvc.perform(get("/repositories/octocat/hello-world"));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("octocat/Hello-World"))
                .andExpect(jsonPath("$.stars").value(3200));
        github.verify(3, getRequestedFor(urlEqualTo(GITHUB_PATH)));
    }

    @Test
    void getRepository_githubAlwaysFailsWith500_returnsBadGatewayAfterThreeCalls() throws Exception {
        // given
        github.stubFor(WireMock.get(GITHUB_PATH).willReturn(serverError()));

        // when
        var result = mockMvc.perform(get("/repositories/octocat/hello-world"));

        // then: GithubClientConfig allows 3 calls in total, then the error reaches the client
        result.andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("GitHub API request failed"));
        github.verify(3, getRequestedFor(urlEqualTo(GITHUB_PATH)));
    }

    @Test
    void getRepository_notFoundOnGithub_returnsNotFoundWithoutRetry() throws Exception {
        // given
        github.stubFor(WireMock.get(GITHUB_PATH).willReturn(notFound()));

        // when
        var result = mockMvc.perform(get("/repositories/octocat/hello-world"));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Repository octocat/hello-world not found"));
        github.verify(1, getRequestedFor(urlEqualTo(GITHUB_PATH)));
    }
}
