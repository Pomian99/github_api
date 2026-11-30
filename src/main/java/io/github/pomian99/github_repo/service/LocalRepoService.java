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
    private final GithubRepoService githubRepoService;
    private final LocalRepoRepository localRepoRepository;

    // Without @Transactional on purpose: a transaction would hold a database connection
    // while waiting for GitHub. Each repository call runs in its own short transaction.
    public RepoDetail save(String owner, String repo) {
        // Business Validation: repositories.full_name is unique, so a repository saved before
        // is refused. Checked first, so GitHub is not asked in vain.
        if (localRepoRepository.existsByFullNameIgnoreCase(owner + "/" + repo)) {
            throw new RepositoryAlreadySavedException(owner, repo);
        }

        RepoDetail fetched = githubRepoService.getRepoDetail(owner, repo);
        LocalRepositoryDetail saved = localRepoRepository.save(toEntity(fetched));
        log.info("Saved repository {} with id {}", saved.getFullName(), saved.getId());
        return toRepoDetail(saved);
    }

    @Transactional(readOnly = true)
    public RepoDetail findSaved(String owner, String repo) {
        LocalRepositoryDetail repository = localRepoRepository.findByFullNameIgnoreCase(owner + "/" + repo)
                .orElseThrow(() -> new RepositoryNotSavedException(owner, repo));
        return toRepoDetail(repository);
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
