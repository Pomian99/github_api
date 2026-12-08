package io.github.pomian99.github_repo.service;

import io.github.pomian99.github_repo.exception.RepositoryAlreadySavedException;
import io.github.pomian99.github_repo.exception.RepositoryNotSavedException;
import io.github.pomian99.github_repo.model.LocalRepositoryDetail;
import io.github.pomian99.github_repo.model.RepoDetail;
import io.github.pomian99.github_repo.repository.LocalRepoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class LocalRepoService {
    // GitHub's full_name joins the owner and the repository name with a slash, e.g. "owner/test-repo".
    private static final String FULL_NAME_SEPARATOR = "/";

    private final GithubRepoService githubRepoService;
    private final LocalRepoRepository localRepoRepository;

    // Without @Transactional on purpose: a transaction would hold a database connection
    // while waiting for GitHub. Each repository call runs in its own short transaction.
    public RepoDetail save(String owner, String repo) {
        // Business Validation: repositories.full_name is unique, so a repository saved before
        // is refused. Checked first, so GitHub is not asked in vain.
        if (localRepoRepository.existsByFullNameIgnoreCase(fullName(owner, repo))) {
            throw new RepositoryAlreadySavedException(owner, repo);
        }

        RepoDetail fetched = githubRepoService.getRepoDetail(owner, repo);
        LocalRepositoryDetail saved = localRepoRepository.save(toEntity(fetched));
        log.info("Saved repository {} with id {}", saved.getFullName(), saved.getId());
        return toRepoDetail(saved);
    }

    // Without @Transactional for the same reason as save. The entity read here is detached
    // by the time GitHub answers, so save() merges the changes into the existing row by its id.
    public RepoDetail update(String owner, String repo) {
        // Only a saved repository can be updated. Checked first, so GitHub is not asked in vain.
        LocalRepositoryDetail repository = localRepoRepository.findByFullNameIgnoreCase(fullName(owner, repo))
                .orElseThrow(() -> new RepositoryNotSavedException(owner, repo));

        RepoDetail fetched = githubRepoService.getRepoDetail(owner, repo);
        repository.setFullName(fetched.fullName());
        repository.setDescription(fetched.description());
        repository.setCloneUrl(fetched.cloneUrl());
        repository.setStars(fetched.stars());
        repository.setCreatedAt(fetched.createdAt());

        LocalRepositoryDetail updated = localRepoRepository.save(repository);
        log.info("Updated repository {} with id {}", updated.getFullName(), updated.getId());
        return toRepoDetail(updated);
    }

    // GitHub is not asked here, so one transaction can cover the lookup and the delete.
    @Transactional
    public void delete(String owner, String repo) {
        LocalRepositoryDetail repository = localRepoRepository.findByFullNameIgnoreCase(fullName(owner, repo))
                .orElseThrow(() -> new RepositoryNotSavedException(owner, repo));
        localRepoRepository.delete(repository);
        log.info("Deleted repository {} with id {}", repository.getFullName(), repository.getId());
    }

    @Transactional(readOnly = true)
    public RepoDetail findSaved(String owner, String repo) {
        LocalRepositoryDetail repository = localRepoRepository.findByFullNameIgnoreCase(fullName(owner, repo))
                .orElseThrow(() -> new RepositoryNotSavedException(owner, repo));
        return toRepoDetail(repository);
    }

    private static String fullName(String owner, String repo) {
        return owner + FULL_NAME_SEPARATOR + repo;
    }

    private static LocalRepositoryDetail toEntity(RepoDetail detail) {
        return new LocalRepositoryDetail(
                null,
                detail.fullName(),
                detail.description(),
                detail.cloneUrl(),
                detail.stars(),
                detail.createdAt()
        );
    }

    private static RepoDetail toRepoDetail(LocalRepositoryDetail repository) {
        return new RepoDetail(
                repository.getFullName(),
                repository.getDescription(),
                repository.getCloneUrl(),
                repository.getStars(),
                repository.getCreatedAt()
        );
    }
}
