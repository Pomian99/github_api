package io.github.pomian99.github_repo.controller;

import feign.FeignException;
import feign.Request;
import io.github.pomian99.github_repo.exception.RepositoryNotFoundException;
import io.github.pomian99.github_repo.service.GithubRepoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GithubRepoController.class)
class GithubRepoControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    GithubRepoService githubRepoService;

    @Test
    void getRepository_notFoundOnGithub_returnsProblemDetail() throws Exception {
        // given
        when(githubRepoService.getRepoDetail("octocat", "missing"))
                .thenThrow(new RepositoryNotFoundException("octocat", "missing"));

        // when
        var result = mockMvc.perform(get("/repositories/octocat/missing"));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Repository octocat/missing not found"));
    }

    @Test
    void getRepository_githubFails_returnsBadGateway() throws Exception {
        // given
        when(githubRepoService.getRepoDetail("octocat", "hello-world"))
                .thenThrow(new FeignException.ServiceUnavailable(
                        "GitHub is down", githubRequest(), null, null
                ));

        // when
        var result = mockMvc.perform(get("/repositories/octocat/hello-world"));

        // then
        result.andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("GitHub API request failed"));
    }

    @Test
    void deleteRepository_methodNotSupported_returnsMethodNotAllowed() throws Exception {
        // when
        var result = mockMvc.perform(delete("/repositories/octocat/hello-world"));

        // then
        result.andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.detail").value("Method DELETE is not supported here"));
    }

    @Test
    void unknownRoute_returnsNoSuchEndpoint() throws Exception {
        // when
        var result = mockMvc.perform(get("/no-such-route"));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No such endpoint"));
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
