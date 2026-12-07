package io.github.pomian99.github_repo.controller;

import io.github.pomian99.github_repo.model.RepoDetail;
import io.github.pomian99.github_repo.service.GithubRepoService;
import io.github.pomian99.github_repo.service.LocalRepoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/repositories")
@RequiredArgsConstructor
public class GithubRepoController {
    private final GithubRepoService githubRepoService;
    private final LocalRepoService localRepoService;

    @GetMapping("/{owner}/{repository-name}")
    public RepoDetail getRepository(@PathVariable("owner") String owner,
                                    @PathVariable("repository-name") String repositoryName) {
        return githubRepoService.getRepoDetail(owner, repositoryName);
    }

    @PostMapping("/{owner}/{repository-name}")
    @ResponseStatus(HttpStatus.CREATED)
    public RepoDetail saveRepository(@PathVariable("owner") String owner,
                                     @PathVariable("repository-name") String repositoryName) {
        return localRepoService.save(owner, repositoryName);
    }

    @PutMapping("/{owner}/{repository-name}")
    public RepoDetail updateRepository(@PathVariable("owner") String owner,
                                       @PathVariable("repository-name") String repositoryName) {
        return localRepoService.update(owner, repositoryName);
    }

    @DeleteMapping("/{owner}/{repository-name}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRepository(@PathVariable("owner") String owner,
                                 @PathVariable("repository-name") String repositoryName) {
        localRepoService.delete(owner, repositoryName);
    }
}
