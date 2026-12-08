package io.github.pomian99.github_repo.controller;

import io.github.pomian99.github_repo.model.RepoDetail;
import io.github.pomian99.github_repo.service.LocalRepoService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/local/repositories")
@RequiredArgsConstructor
public class LocalRepoController {
    private final LocalRepoService localRepoService;

    @GetMapping("/{owner}/{repository-name}")
    public RepoDetail getSavedRepository(@PathVariable("owner") String owner,
                                         @PathVariable("repository-name") String repositoryName) {
        return localRepoService.findSaved(owner, repositoryName);
    }
}
