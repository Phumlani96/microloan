package com.microloan.domain.repository;
import com.microloan.domain.entity.AffordabilityProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.*;
@Repository
public interface AffordabilityRepository extends JpaRepository<AffordabilityProfile, UUID> {
    Optional<AffordabilityProfile> findTopByUserIdOrderByCalculatedAtDesc(UUID userId);
}
