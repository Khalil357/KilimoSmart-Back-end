package com.khalil.kilimosmart.features.farmplot;

import com.khalil.kilimosmart.features.auth.User;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Thin REST controller delegating all business logic to FarmPlotService (SRP).
 */
@RestController
@RequestMapping("/api/plots")
@CrossOrigin(origins = "*")
public class FarmPlotController {

    private final FarmPlotService farmPlotService;

    public FarmPlotController(FarmPlotService farmPlotService) {
        this.farmPlotService = farmPlotService;
    }

    @GetMapping
    public ResponseEntity<List<FarmPlot>> getMyPlots(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(farmPlotService.getPlotsForUser(user));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createPlot(@AuthenticationPrincipal User user,
                                                          @RequestBody Map<String, Object> body) {
        return ResponseEntity.ok(farmPlotService.createPlot(user, body));
    }

    @GetMapping("/{plotId}/calendar")
    public ResponseEntity<Map<String, Object>> getPlotCalendar(@AuthenticationPrincipal User user,
                                                               @PathVariable Long plotId) {
        return ResponseEntity.ok(farmPlotService.getPlotCalendar(user, plotId));
    }

    @PatchMapping("/tasks/{taskId}/toggle")
    public ResponseEntity<CalendarTask> toggleTask(@AuthenticationPrincipal User user,
                                                   @PathVariable Long taskId) {
        return ResponseEntity.ok(farmPlotService.toggleTask(user, taskId));
    }

    @DeleteMapping("/{plotId}")
    public ResponseEntity<Void> deletePlot(@AuthenticationPrincipal User user,
                                           @PathVariable Long plotId) {
        farmPlotService.deletePlot(user, plotId);
        return ResponseEntity.noContent().build();
    }
}
