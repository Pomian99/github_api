package io.github.pomian99.github_repo.controller;

import io.github.pomian99.github_repo.exception.RepositoryNotSavedException;
import io.github.pomian99.github_repo.model.RepoDetail;
import io.github.pomian99.github_repo.service.LocalRepoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LocalRepoController.class)
class LocalRepoControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    LocalRepoService localRepoService;

    @Test
    void getSavedRepository_saved_returnsDetails() throws Exception {
        // given
        when(localRepoService.findSaved("octocat", "hello-world")).thenReturn(new RepoDetail(
                "octocat/Hello-World",
                "My first repository on GitHub!",
                "https://github.com/octocat/Hello-World.git",
                3200,
                Instant.parse("2011-01-26T19:01:12Z")
        ));

        // when
        var result = mockMvc.perform(get("/local/repositories/octocat/hello-world"));

        // then
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("octocat/Hello-World"))
                .andExpect(jsonPath("$.description").value("My first repository on GitHub!"))
                .andExpect(jsonPath("$.cloneUrl").value("https://github.com/octocat/Hello-World.git"))
                .andExpect(jsonPath("$.stars").value(3200))
                .andExpect(jsonPath("$.createdAt").value("2011-01-26T19:01:12Z"));
    }

    @Test
    void getSavedRepository_notSaved_returnsNotFound() throws Exception {
        // given
        when(localRepoService.findSaved("octocat", "hello-world"))
                .thenThrow(new RepositoryNotSavedException("octocat", "hello-world"));

        // when
        var result = mockMvc.perform(get("/local/repositories/octocat/hello-world"));

        // then
        result.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Repository octocat/hello-world is not saved"));
    }
}
