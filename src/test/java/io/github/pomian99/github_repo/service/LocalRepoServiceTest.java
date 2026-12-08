package io.github.pomian99.github_repo.service;

import io.github.pomian99.github_repo.exception.RepositoryAlreadySavedException;
import io.github.pomian99.github_repo.exception.RepositoryNotFoundException;
import io.github.pomian99.github_repo.exception.RepositoryNotSavedException;
import io.github.pomian99.github_repo.mapper.RepoDetailMapper;
import io.github.pomian99.github_repo.model.LocalRepositoryDetail;
import io.github.pomian99.github_repo.model.RepoDetail;
import io.github.pomian99.github_repo.repository.LocalRepoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LocalRepoServiceTest {

    private static final Instant CREATED_AT = Instant.parse("2011-01-26T19:01:12Z");

    @Mock
    GithubRepoService githubRepoService;

    @Mock
    LocalRepoRepository localRepoRepository;

    LocalRepoService localRepoService;

    // The real generated mapper, not a mock: the tests check what ends up in the database
    // and in the response, which is the mapper's work.
    @BeforeEach
    void setUp() {
        RepoDetailMapper mapper = Mappers.getMapper(RepoDetailMapper.class);
        localRepoService = new LocalRepoService(githubRepoService, localRepoRepository, mapper);
    }

    @Test
    void save_notSavedBefore_savesRepositoryFromGithub() {
        // given
        when(localRepoRepository.existsByFullNameIgnoreCase("octocat/hello-world")).thenReturn(false);
        when(githubRepoService.getRepoDetail("octocat", "hello-world")).thenReturn(helloWorld());
        // The service logs the id of the saved repository, so the mocked save has to return
        // something. It returns what it got.
        when(localRepoRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        // when
        RepoDetail result = localRepoService.save("octocat", "hello-world");

        // then
        ArgumentCaptor<LocalRepositoryDetail> captor = ArgumentCaptor.forClass(LocalRepositoryDetail.class);
        verify(localRepoRepository).save(captor.capture());
        LocalRepositoryDetail saved = captor.getValue();
        assertNull(saved.getId());
        assertEquals("octocat/Hello-World", saved.getFullName());
        assertEquals("My first repository on GitHub!", saved.getDescription());
        assertEquals("https://github.com/octocat/Hello-World.git", saved.getCloneUrl());
        assertEquals(3200, saved.getStars());
        assertEquals(CREATED_AT, saved.getCreatedAt());
        assertEquals(helloWorld(), result);
    }

    @Test
    void save_alreadySaved_throwsAlreadySavedWithoutAskingGithub() {
        // given
        when(localRepoRepository.existsByFullNameIgnoreCase("octocat/hello-world")).thenReturn(true);

        // when
        RepositoryAlreadySavedException exception = assertThrows(
                RepositoryAlreadySavedException.class,
                () -> localRepoService.save("octocat", "hello-world")
        );

        // then
        assertEquals("Repository octocat/hello-world is already saved", exception.getMessage());
        verifyNoInteractions(githubRepoService);
        verify(localRepoRepository, never()).save(any());
    }

    @Test
    void save_notFoundOnGithub_savesNothing() {
        // given
        when(localRepoRepository.existsByFullNameIgnoreCase("octocat/missing")).thenReturn(false);
        when(githubRepoService.getRepoDetail("octocat", "missing"))
                .thenThrow(new RepositoryNotFoundException("octocat", "missing"));

        // when
        assertThrows(
                RepositoryNotFoundException.class,
                () -> localRepoService.save("octocat", "missing")
        );

        // then
        verify(localRepoRepository, never()).save(any());
    }

    @Test
    void update_saved_overwritesRowWithDataFromGithub() {
        // given
        LocalRepositoryDetail stored = new LocalRepositoryDetail(
                7L,
                "owner/test-repo",
                "Old description",
                "https://github.com/owner/test-repo.git",
                10,
                Instant.parse("2020-01-01T12:00:00Z")
        );
        when(localRepoRepository.findByFullNameIgnoreCase("owner/test-repo")).thenReturn(Optional.of(stored));
        when(githubRepoService.getRepoDetail("owner", "test-repo")).thenReturn(testRepoFromGithub());
        when(localRepoRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        // when
        RepoDetail result = localRepoService.update("owner", "test-repo");

        // then
        ArgumentCaptor<LocalRepositoryDetail> captor = ArgumentCaptor.forClass(LocalRepositoryDetail.class);
        verify(localRepoRepository).save(captor.capture());
        LocalRepositoryDetail saved = captor.getValue();
        assertEquals(7L, saved.getId());
        assertEquals("owner/Test-Repo", saved.getFullName());
        assertEquals("Test repository", saved.getDescription());
        assertEquals("https://github.com/owner/Test-Repo.git", saved.getCloneUrl());
        assertEquals(100, saved.getStars());
        assertEquals(Instant.parse("2020-01-01T12:00:00Z"), saved.getCreatedAt());
        assertEquals(testRepoFromGithub(), result);
    }

    @Test
    void update_notSaved_throwsNotSavedWithoutAskingGithub() {
        // given
        when(localRepoRepository.findByFullNameIgnoreCase("owner/test-repo")).thenReturn(Optional.empty());

        // when
        RepositoryNotSavedException exception = assertThrows(
                RepositoryNotSavedException.class,
                () -> localRepoService.update("owner", "test-repo")
        );

        // then
        assertEquals("Repository owner/test-repo is not saved", exception.getMessage());
        verifyNoInteractions(githubRepoService);
        verify(localRepoRepository, never()).save(any());
    }

    @Test
    void update_notFoundOnGithub_savesNothing() {
        // given
        LocalRepositoryDetail stored = new LocalRepositoryDetail(
                7L,
                "owner/test-repo",
                "Old description",
                "https://github.com/owner/test-repo.git",
                10,
                Instant.parse("2020-01-01T12:00:00Z")
        );
        when(localRepoRepository.findByFullNameIgnoreCase("owner/test-repo")).thenReturn(Optional.of(stored));
        when(githubRepoService.getRepoDetail("owner", "test-repo"))
                .thenThrow(new RepositoryNotFoundException("owner", "test-repo"));

        // when
        assertThrows(
                RepositoryNotFoundException.class,
                () -> localRepoService.update("owner", "test-repo")
        );

        // then
        verify(localRepoRepository, never()).save(any());
    }

    @Test
    void delete_saved_deletesRowWithoutAskingGithub() {
        // given
        LocalRepositoryDetail stored = new LocalRepositoryDetail(
                7L,
                "owner/test-repo",
                "Test repository",
                "https://github.com/owner/test-repo.git",
                100,
                Instant.parse("2020-01-01T12:00:00Z")
        );
        when(localRepoRepository.findByFullNameIgnoreCase("owner/test-repo")).thenReturn(Optional.of(stored));

        // when
        localRepoService.delete("owner", "test-repo");

        // then
        verify(localRepoRepository).delete(stored);
        verifyNoInteractions(githubRepoService);
    }

    @Test
    void delete_notSaved_throwsNotSavedAndDeletesNothing() {
        // given
        when(localRepoRepository.findByFullNameIgnoreCase("owner/test-repo")).thenReturn(Optional.empty());

        // when
        RepositoryNotSavedException exception = assertThrows(
                RepositoryNotSavedException.class,
                () -> localRepoService.delete("owner", "test-repo")
        );

        // then
        assertEquals("Repository owner/test-repo is not saved", exception.getMessage());
        verify(localRepoRepository, never()).delete(any());
    }

    @Test
    void findSaved_saved_returnsStoredDetails() {
        // given
        LocalRepositoryDetail stored = new LocalRepositoryDetail(
                1L,
                "octocat/Hello-World",
                "My first repository on GitHub!",
                "https://github.com/octocat/Hello-World.git",
                3200,
                CREATED_AT
        );
        when(localRepoRepository.findByFullNameIgnoreCase("octocat/hello-world")).thenReturn(Optional.of(stored));

        // when
        RepoDetail result = localRepoService.findSaved("octocat", "hello-world");

        // then
        assertEquals(helloWorld(), result);
        verifyNoInteractions(githubRepoService);
    }

    @Test
    void findSaved_notSaved_throwsNotSaved() {
        // given
        when(localRepoRepository.findByFullNameIgnoreCase("octocat/hello-world")).thenReturn(Optional.empty());

        // when
        RepositoryNotSavedException exception = assertThrows(
                RepositoryNotSavedException.class,
                () -> localRepoService.findSaved("octocat", "hello-world")
        );

        // then
        assertEquals("Repository octocat/hello-world is not saved", exception.getMessage());
    }

    // GitHub's current state differs from the stored row: other case in the name, new
    // description, more stars.
    private static RepoDetail testRepoFromGithub() {
        return new RepoDetail(
                "owner/Test-Repo",
                "Test repository",
                "https://github.com/owner/Test-Repo.git",
                100,
                Instant.parse("2020-01-01T12:00:00Z")
        );
    }

    private static RepoDetail helloWorld() {
        return new RepoDetail(
                "octocat/Hello-World",
                "My first repository on GitHub!",
                "https://github.com/octocat/Hello-World.git",
                3200,
                CREATED_AT
        );
    }
}
