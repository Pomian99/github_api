package io.github.pomian99.github_repo.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;


@JsonIgnoreProperties(ignoreUnknown = true)
public record GithubRepo(
        @JsonProperty("full_name") String fullName,
        String description,
        @JsonProperty("clone_url") String cloneUrl,
        @JsonProperty("stargazers_count") int stargazersCount,
        @JsonProperty("created_at") Instant createdAt
) {
}
