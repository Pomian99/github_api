package io.github.pomian99.github_repo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Entity
@Table(name = "repositories")
public class LocalRepositoryDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String fullName;

    @Column(length = 1024)
    private String description;

    @Column(nullable = false)
    private String cloneUrl;

    @Column(nullable = false)
    private int stars;

    @Column(nullable = false)
    private Instant createdAt;

    // Overwrites the stored details with what GitHub returns now. The id stays, so the row
    // is updated, not added.
    public void update(RepoDetail detail) {
        this.fullName = detail.fullName();
        this.description = detail.description();
        this.cloneUrl = detail.cloneUrl();
        this.stars = detail.stars();
        this.createdAt = detail.createdAt();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof LocalRepositoryDetail other)) {
            return false;
        }
        return id != null && id.equals(other.getId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
