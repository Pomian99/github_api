package io.github.pomian99.github_repo.service;

import feign.FeignException;
import io.github.pomian99.github_repo.client.GithubRepoClient;
import io.github.pomian99.github_repo.exception.RepositoryNotFoundException;
import io.github.pomian99.github_repo.model.RepoDetail;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GithubRepoService {
    private final GithubRepoClient githubRepoClient;

    public RepoDetail getRepoDetail(String owner, String repo) {
        try {
            return RepoDetail.from(githubRepoClient.getRepo(owner, repo));
        } catch (FeignException.NotFound e) {
            throw new RepositoryNotFoundException(owner, repo);
        }
    }
}
