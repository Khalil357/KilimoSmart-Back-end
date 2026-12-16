package com.khalil.kilimosmart.features.farmplot;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FarmPlotRepository extends JpaRepository<FarmPlot, Long> {
    List<FarmPlot> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<FarmPlot> findByIdAndUserId(Long id, Long userId);
}
