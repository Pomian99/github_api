package io.github.pomian99.github_repo.controller;

import io.github.pomian99.github_repo.model.RepoDetail;
import io.github.pomian99.github_repo.service.GithubRepoService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/repositories")
@RequiredArgsConstructor
public class GithubRepoController {
    private final GithubRepoService githubRepoService;

    @GetMapping("/{owner}/{repository-name}")
    public RepoDetail getRepository(@PathVariable("owner") String owner,
                                    @PathVariable("repository-name") String repositoryName) {
        return githubRepoService.getRepoDetail(owner, repositoryName);
    }
}
