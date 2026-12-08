package io.github.pomian99.github_repo.service;

import feign.FeignException;
import io.github.pomian99.github_repo.client.GithubRepoClient;
import io.github.pomian99.github_repo.exception.RepositoryNotFoundException;
import io.github.pomian99.github_repo.model.RepoDetail;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class GithubRepoService {
    private final GithubRepoClient githubRepoClient;

    public RepoDetail getRepoDetail(String owner, String repo) {
        log.debug("Fetching repository {}/{} from GitHub", owner, repo);
        try {
            return RepoDetail.from(githubRepoClient.getRepo(owner, repo));
        } catch (FeignException.NotFound e) {
            throw new RepositoryNotFoundException(owner, repo);
        }
    }
}
