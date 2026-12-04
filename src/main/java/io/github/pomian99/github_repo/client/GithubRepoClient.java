package io.github.pomian99.github_repo.client;

import io.github.pomian99.github_repo.model.GithubRepo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "github",
        configuration = GithubClientConfig.class,
        fallbackFactory = GithubRepoClientFallbackFactory.class
)
public interface GithubRepoClient {

    @GetMapping("/repos/{owner}/{repo}")
    GithubRepo getRepo(@PathVariable("owner") String owner, @PathVariable("repo") String repo);
}
