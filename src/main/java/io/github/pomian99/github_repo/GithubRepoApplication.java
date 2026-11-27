package io.github.pomian99.github_repo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class GithubRepoApplication {

	public static void main(String[] args) {
		SpringApplication.run(GithubRepoApplication.class, args);
	}

}
