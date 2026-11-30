package io.github.pomian99.github_repo.repository;

import io.github.pomian99.github_repo.model.LocalRepositoryDetail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LocalRepoRepository extends JpaRepository<LocalRepositoryDetail, Long> {
    // GitHub treats owner and repository names case-insensitively, so the lookups do too.
    Optional<LocalRepositoryDetail> findByFullNameIgnoreCase(String fullName);

    boolean existsByFullNameIgnoreCase(String fullName);
}
