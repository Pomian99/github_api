package io.github.pomian99.github_repo.controller;

import feign.FeignException;
import feign.Request;
import io.github.pomian99.github_repo.exception.GithubUnavailableException;
import io.github.pomian99.github_repo.exception.RepositoryAlreadySavedException;
import io.github.pomian99.github_repo.exception.RepositoryNotFoundException;
import io.github.pomian99.github_repo.exception.RepositoryNotSavedException;
import io.github.pomian99.github_repo.model.RepoDetail;
import io.github.pomian99.github_repo.service.GithubRepoService;
import io.github.pomian99.github_repo.service.LocalRepoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GithubRepoController.class)
class GithubRepoControllerTest {

    private static final RepoDetail HELLO_WORLD = new RepoDetail(
            "octocat/Hello-World",
            "My first repository on GitHub!",
            "https://github.com/octocat/Hello-World.git",
            3200,
            Instant.parse("2011-01-26T19:01:12Z")
    );

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    GithubRepoService githubRepoService;

    @MockitoBean
    LocalRepoService localRepoService;

    @Test
    void saveRepository_notSavedBefore_returnsCreatedWithDetails() throws Exception {
        // given
        when(localRepoService.save("octocat", "hello-world")).thenReturn(HELLO_WORLD);

        // when
        var result = mockMvc.perform(post("/repositories/octocat/hello-world"));

        // then
        result.andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("octocat/Hello-World"))
                .andExpect(jsonPath("$.description").value("My first repository on GitHub!"))
                .andExpect(jsonPath("$.cloneUrl").value("https://github.com/octocat/Hello-World.git"))
                .andExpect(jsonPath("$.stars").value(3200))
                .andExpect(jsonPath("$.createdAt").value("2011-01-26T19:01:12Z"));
    }

    @Test
    void saveRepository_alreadySaved_returnsConflict() throws Exception {
        // given
        when(localRepoService.save("octocat", "hello-world"))
                .thenThrow(new RepositoryAlreadySavedException("octocat", "hello-world"));

        // when
        var result = mockMvc.perform(post("/repositories/octocat/hello-world"));

        // then
        result.andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Repository octocat/hello-world is already saved"));
    }

    @Test
    void saveRepository_notFoundOnGithub_returnsNotFound() throws Exception {
        // given
        when(localRepoService.save("octocat", "missing"))
                .thenThrow(new RepositoryNotFoundException("octocat", "missing"));

        // when
        var result = mockMvc.perform(post("/repositories/octocat/missing"));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Repository octocat/missing not found"));
    }

    @Test
    void updateRepository_saved_returnsOkWithRefreshedDetails() throws Exception {
        // given
        when(localRepoService.update("owner", "test-repo")).thenReturn(new RepoDetail(
                "owner/test-repo",
                "Test repository",
                "https://github.com/owner/test-repo.git",
                100,
                Instant.parse("2020-01-01T12:00:00Z")
        ));

        // when
        var result = mockMvc.perform(put("/repositories/owner/test-repo"));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("owner/test-repo"))
                .andExpect(jsonPath("$.description").value("Test repository"))
                .andExpect(jsonPath("$.cloneUrl").value("https://github.com/owner/test-repo.git"))
                .andExpect(jsonPath("$.stars").value(100))
                .andExpect(jsonPath("$.createdAt").value("2020-01-01T12:00:00Z"));
    }

    @Test
    void updateRepository_notSaved_returnsNotFound() throws Exception {
        // given
        when(localRepoService.update("owner", "test-repo"))
                .thenThrow(new RepositoryNotSavedException("owner", "test-repo"));

        // when
        var result = mockMvc.perform(put("/repositories/owner/test-repo"));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Repository owner/test-repo is not saved"));
    }

    @Test
    void deleteRepository_saved_returnsNoContent() throws Exception {
        // when
        var result = mockMvc.perform(delete("/repositories/owner/test-repo"));

        // then
        result.andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(localRepoService).delete("owner", "test-repo");
    }

    @Test
    void deleteRepository_notSaved_returnsNotFound() throws Exception {
        // given
        doThrow(new RepositoryNotSavedException("owner", "test-repo"))
                .when(localRepoService).delete("owner", "test-repo");

        // when
        var result = mockMvc.perform(delete("/repositories/owner/test-repo"));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Repository owner/test-repo is not saved"));
    }

    @Test
    void getRepository_foundOnGithub_returnsDetails() throws Exception {
        // given
        when(githubRepoService.getRepoDetail("owner", "test-repo")).thenReturn(new RepoDetail(
                "owner/test-repo",
                "Test repository",
                "https://github.com/owner/test-repo.git",
                100,
                Instant.parse("2020-01-01T12:00:00Z")
        ));

        // when
        var result = mockMvc.perform(get("/repositories/owner/test-repo"));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("owner/test-repo"))
                .andExpect(jsonPath("$.description").value("Test repository"))
                .andExpect(jsonPath("$.cloneUrl").value("https://github.com/owner/test-repo.git"))
                .andExpect(jsonPath("$.stars").value(100))
                .andExpect(jsonPath("$.createdAt").value("2020-01-01T12:00:00Z"));
    }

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
    void getRepository_githubUnavailable_returnsServiceUnavailable() throws Exception {
        // given
        when(githubRepoService.getRepoDetail("owner", "test-repo"))
                .thenThrow(new GithubUnavailableException("owner", "test-repo"));

        // when
        var result = mockMvc.perform(get("/repositories/owner/test-repo"));

        // then
        result.andExpect(status().isServiceUnavailable())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.detail").value(
                        "GitHub is temporarily unavailable, cannot fetch repository owner/test-repo"
                ));
    }

    @Test
    void patchRepository_methodNotSupported_returnsMethodNotAllowed() throws Exception {
        // when
        var result = mockMvc.perform(patch("/repositories/octocat/hello-world"));

        // then
        result.andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.detail").value("Method PATCH is not supported here"));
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
