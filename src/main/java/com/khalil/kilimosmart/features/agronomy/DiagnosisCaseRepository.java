package com.khalil.kilimosmart.features.agronomy;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface DiagnosisCaseRepository extends JpaRepository<DiagnosisCase, Long> {
    List<DiagnosisCase> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);
    List<DiagnosisCase> findByStatusInOrderByCreatedAtDesc(List<String> statuses);
    List<DiagnosisCase> findByCreatedAtAfterOrderByCreatedAtDesc(LocalDateTime since);
}
