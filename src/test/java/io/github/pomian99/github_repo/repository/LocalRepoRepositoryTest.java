package io.github.pomian99.github_repo.repository;

import io.github.pomian99.github_repo.model.LocalRepositoryDetail;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class LocalRepoRepositoryTest {

    private static final Instant CREATED_AT = Instant.parse("2012-10-19T15:02:57Z");

    @Autowired
    LocalRepoRepository localRepoRepository;

    @AfterEach
    void deleteSavedRepositories() {
        localRepoRepository.deleteAll();
    }

    @Test
    void save_newRepository_storesAllFields() {
        // given
        LocalRepositoryDetail repository = springBoot();

        // when
        LocalRepositoryDetail saved = localRepoRepository.save(repository);

        // then
        assertNotNull(saved.getId());
        LocalRepositoryDetail found = localRepoRepository.findById(saved.getId()).orElseThrow();
        assertEquals("spring-projects/spring-boot", found.getFullName());
        assertEquals("Spring Boot helps you to create Spring-powered applications", found.getDescription());
        assertEquals("https://github.com/spring-projects/spring-boot.git", found.getCloneUrl());
        assertEquals(82028, found.getStars());
        assertEquals(CREATED_AT, found.getCreatedAt());
    }

    @Test
    void findByFullNameIgnoreCase_nameInDifferentCase_returnsSavedRepository() {
        // given
        localRepoRepository.save(springBoot());

        // when
        Optional<LocalRepositoryDetail> found =
                localRepoRepository.findByFullNameIgnoreCase("Spring-Projects/Spring-Boot");

        // then
        assertTrue(found.isPresent());
        assertEquals("spring-projects/spring-boot", found.get().getFullName());
    }

    @Test
    void findByFullNameIgnoreCase_unknownName_returnsEmpty() {
        // given
        localRepoRepository.save(springBoot());

        // when
        Optional<LocalRepositoryDetail> found =
                localRepoRepository.findByFullNameIgnoreCase("spring-projects/spring-framework");

        // then
        assertTrue(found.isEmpty());
    }

    @Test
    void existsByFullNameIgnoreCase_nameInDifferentCase_returnsTrue() {
        // given
        localRepoRepository.save(springBoot());

        // when
        boolean exists = localRepoRepository.existsByFullNameIgnoreCase("SPRING-PROJECTS/SPRING-BOOT");

        // then
        assertTrue(exists);
    }

    @Test
    void existsByFullNameIgnoreCase_unknownName_returnsFalse() {
        // given
        localRepoRepository.save(springBoot());

        // when
        boolean exists = localRepoRepository.existsByFullNameIgnoreCase("spring-projects/spring-framework");

        // then
        assertFalse(exists);
    }

    @Test
    void saveAndFlush_fullNameAlreadyStored_throwsDataIntegrityViolation() {
        // given
        localRepoRepository.save(springBoot());

        // when / then
        assertThrows(
                DataIntegrityViolationException.class,
                () -> localRepoRepository.saveAndFlush(springBoot())
        );
    }

    private static LocalRepositoryDetail springBoot() {
        return new LocalRepositoryDetail(
                null,
                "spring-projects/spring-boot",
                "Spring Boot helps you to create Spring-powered applications",
                "https://github.com/spring-projects/spring-boot.git",
                82028,
                CREATED_AT
        );
    }
}
