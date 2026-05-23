package com.microloan.domain.repository;
import com.microloan.domain.entity.RiskScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.*;
@Repository
public interface RiskScoreRepository extends JpaRepository<RiskScore, UUID> {
    Optional<RiskScore> findTopByUserIdOrderByGeneratedAtDesc(UUID userId);
}
