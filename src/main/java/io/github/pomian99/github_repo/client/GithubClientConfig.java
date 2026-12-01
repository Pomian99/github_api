package io.github.pomian99.github_repo.client;

import feign.DefaultRetryer;
import feign.Retryer;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;

public class GithubClientConfig {

    @Bean
    ErrorDecoder githubErrorDecoder() {
        return new GithubErrorDecoder();
    }

    @Bean
    Retryer githubRetryer() {
        return new DefaultRetryer(100, 1000, 3);
    }
}
