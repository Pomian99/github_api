package io.github.pomian99.github_repo.mapper;

import io.github.pomian99.github_repo.model.LocalRepositoryDetail;
import io.github.pomian99.github_repo.model.RepoDetail;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface RepoDetailMapper {
    RepoDetail toDto(LocalRepositoryDetail repository);

    // The database generates the id when the row is inserted.
    @Mapping(target = "id", ignore = true)
    LocalRepositoryDetail toEntity(RepoDetail detail);
}
