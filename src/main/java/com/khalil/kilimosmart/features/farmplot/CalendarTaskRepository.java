package com.khalil.kilimosmart.features.farmplot;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CalendarTaskRepository extends JpaRepository<CalendarTask, Long> {
    List<CalendarTask> findByFarmPlotIdOrderByStageOrderAsc(Long farmPlotId);
    void deleteByFarmPlotId(Long farmPlotId);
}
