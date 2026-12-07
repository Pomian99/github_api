package io.github.pomian99.github_repo.controller;

import io.github.pomian99.github_repo.client.GithubRepoClient;
import io.github.pomian99.github_repo.model.GithubRepo;
import io.github.pomian99.github_repo.repository.LocalRepoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The whole application on H2: controllers, services, Liquibase schema and JPA together.
 * Only the GitHub client is replaced, so the tests do not depend on the network.
 */
@SpringBootTest
@AutoConfigureMockMvc
class LocalRepositoryApiIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    LocalRepoRepository localRepoRepository;

    @MockitoBean
    GithubRepoClient githubRepoClient;

    @AfterEach
    void deleteSavedRepositories() {
        localRepoRepository.deleteAll();
    }

    @Test
    void saveThenGetLocal_savedRepository_returnsDataFromDatabase() throws Exception {
        // given
        when(githubRepoClient.getRepo("octocat", "hello-world")).thenReturn(helloWorld());
        mockMvc.perform(post("/repositories/octocat/hello-world"))
                .andExpect(status().isCreated());

        // when: the name is written in a different case than when it was saved
        var result = mockMvc.perform(get("/local/repositories/OCTOCAT/HELLO-WORLD"));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("octocat/Hello-World"))
                .andExpect(jsonPath("$.description").value("My first repository on GitHub!"))
                .andExpect(jsonPath("$.cloneUrl").value("https://github.com/octocat/Hello-World.git"))
                .andExpect(jsonPath("$.stars").value(3200))
                .andExpect(jsonPath("$.createdAt").value("2011-01-26T19:01:12Z"));
    }

    @Test
    void saveTwice_sameRepository_secondReturnsConflictAndKeepsOneRow() throws Exception {
        // given
        when(githubRepoClient.getRepo("octocat", "hello-world")).thenReturn(helloWorld());
        mockMvc.perform(post("/repositories/octocat/hello-world"))
                .andExpect(status().isCreated());

        // when
        var result = mockMvc.perform(post("/repositories/octocat/hello-world"));

        // then
        result.andExpect(status().isConflict());
        assertEquals(1, localRepoRepository.count());
    }

    @Test
    void saveThenUpdate_githubDataChanged_overwritesSameRow() throws Exception {
        // given
        when(githubRepoClient.getRepo("owner", "test-repo")).thenReturn(new GithubRepo(
                "owner/test-repo",
                "Old description",
                "https://github.com/owner/test-repo.git",
                10,
                Instant.parse("2020-01-01T12:00:00Z")
        ));
        mockMvc.perform(post("/repositories/owner/test-repo"))
                .andExpect(status().isCreated());
        Long savedId = localRepoRepository.findByFullNameIgnoreCase("owner/test-repo").orElseThrow().getId();
        when(githubRepoClient.getRepo("owner", "test-repo")).thenReturn(new GithubRepo(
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
                .andExpect(jsonPath("$.description").value("Test repository"))
                .andExpect(jsonPath("$.stars").value(100));
        mockMvc.perform(get("/local/repositories/owner/test-repo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Test repository"))
                .andExpect(jsonPath("$.stars").value(100));
        assertEquals(1, localRepoRepository.count());
        assertEquals(savedId, localRepoRepository.findByFullNameIgnoreCase("owner/test-repo").orElseThrow().getId());
    }

    @Test
    void update_notSaved_returnsNotFoundAndSavesNothing() throws Exception {
        // when
        var result = mockMvc.perform(put("/repositories/owner/test-repo"));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Repository owner/test-repo is not saved"));
        assertEquals(0, localRepoRepository.count());
    }

    @Test
    void saveThenDelete_savedRepository_removesRow() throws Exception {
        // given
        when(githubRepoClient.getRepo("owner", "test-repo")).thenReturn(new GithubRepo(
                "owner/test-repo",
                "Test repository",
                "https://github.com/owner/test-repo.git",
                100,
                Instant.parse("2020-01-01T12:00:00Z")
        ));
        mockMvc.perform(post("/repositories/owner/test-repo"))
                .andExpect(status().isCreated());

        // when: the name is written in a different case than when it was saved
        var result = mockMvc.perform(delete("/repositories/OWNER/TEST-REPO"));

        // then
        result.andExpect(status().isNoContent());
        mockMvc.perform(get("/local/repositories/owner/test-repo"))
                .andExpect(status().isNotFound());
        assertEquals(0, localRepoRepository.count());
    }

    @Test
    void delete_notSaved_returnsNotFound() throws Exception {
        // when
        var result = mockMvc.perform(delete("/repositories/owner/test-repo"));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Repository owner/test-repo is not saved"));
    }

    @Test
    void getLocal_notSaved_returnsNotFound() throws Exception {
        // when
        var result = mockMvc.perform(get("/local/repositories/octocat/hello-world"));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Repository octocat/hello-world is not saved"));
    }

    private static GithubRepo helloWorld() {
        return new GithubRepo(
                "octocat/Hello-World",
                "My first repository on GitHub!",
                "https://github.com/octocat/Hello-World.git",
                3200,
                Instant.parse("2011-01-26T19:01:12Z")
        );
    }
}
