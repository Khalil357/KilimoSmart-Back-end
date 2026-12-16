package com.khalil.kilimosmart.features.farmplot;

import com.khalil.kilimosmart.features.auth.User;
import com.khalil.kilimosmart.features.weather.TanzaniaRegionCatalog;
import com.khalil.kilimosmart.features.weather.WeatherGuardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Single Responsibility: manages FarmPlot lifecycle and weather-adaptive calendar shifting.
 */
@Service
public class FarmPlotService {

    private final FarmPlotRepository farmPlotRepository;
    private final CalendarTaskRepository calendarTaskRepository;
    private final WeatherGuardService weatherGuardService;
    private final CropCalendarGenerator calendarGenerator;

    public FarmPlotService(FarmPlotRepository farmPlotRepository,
                           CalendarTaskRepository calendarTaskRepository,
                           WeatherGuardService weatherGuardService,
                           CropCalendarGenerator calendarGenerator) {
        this.farmPlotRepository = farmPlotRepository;
        this.calendarTaskRepository = calendarTaskRepository;
        this.weatherGuardService = weatherGuardService;
        this.calendarGenerator = calendarGenerator;
    }

    public List<FarmPlot> getPlotsForUser(User user) {
        return farmPlotRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
    }

    @Transactional
    public Map<String, Object> createPlot(User user, Map<String, Object> body) {
        String regionName = String.valueOf(body.getOrDefault("region",
                user.getRegion() != null ? user.getRegion() : "Morogoro"));
        TanzaniaRegionCatalog.RegionProfile profile = weatherGuardService.resolveRegion(regionName);

        FarmPlot plot = new FarmPlot();
        plot.setUser(user);
        plot.setName(String.valueOf(body.getOrDefault("name", "Shamba la " + profile.name())));
        plot.setRegion(profile.name());
        plot.setDistrictWard(body.get("districtWard") != null ? String.valueOf(body.get("districtWard")) : "");
        plot.setLatitude(body.get("latitude") != null ? Double.valueOf(String.valueOf(body.get("latitude"))) : profile.lat());
        plot.setLongitude(body.get("longitude") != null ? Double.valueOf(String.valueOf(body.get("longitude"))) : profile.lon());
        plot.setSizeAcres(body.get("sizeAcres") != null ? Double.valueOf(String.valueOf(body.get("sizeAcres"))) : 1.5);
        plot.setSoilType(body.get("soilType") != null && !String.valueOf(body.get("soilType")).isBlank()
                ? String.valueOf(body.get("soilType")) : profile.defaultSoil());
        plot.setEstimatedPh(profile.estimatedPh());
        plot.setSoilAdvisorySw(profile.soilAdviceSw());
        plot.setSoilAdvisoryEn(profile.soilAdviceEn());
        plot.setIrrigated(Boolean.parseBoolean(String.valueOf(body.getOrDefault("irrigated", "false"))));
        plot.setPrimaryCrop(String.valueOf(body.getOrDefault("primaryCrop", "Mahindi (Maize)")));
        plot.setIntercrop(body.get("intercrop") != null ? String.valueOf(body.get("intercrop")) : "");

        String dateRaw = body.get("plantingDate") != null ? String.valueOf(body.get("plantingDate")) : "";
        plot.setPlantingDate(dateRaw.isBlank() ? LocalDate.now() : LocalDate.parse(dateRaw));

        FarmPlot saved = farmPlotRepository.save(plot);
        List<CalendarTask> generated = Objects.requireNonNull(calendarGenerator.buildTasks(saved));
        List<CalendarTask> tasks = calendarTaskRepository.saveAll(generated);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("plot", saved);
        resp.put("tasks", tasks);
        resp.put("recommendedVarieties", profile.recommendedVarieties());
        return resp;
    }

    public Map<String, Object> getPlotCalendar(User user, Long plotId) {
        FarmPlot plot = farmPlotRepository.findByIdAndUserId(plotId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Farm plot not found"));
        Map<String, Object> guard = weatherGuardService.evaluateWeatherGuard(
                plot.getRegion(), plot.getLatitude(), plot.getLongitude());
        List<CalendarTask> tasks = applyWeatherShifts(plot, guard);

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("plot", plot);
        resp.put("tasks", tasks);
        resp.put("weatherGuard", guard);
        return resp;
    }

    public CalendarTask toggleTask(User user, Long taskId) {
        Long safeId = Objects.requireNonNull(taskId, "Task id is required");
        CalendarTask task = calendarTaskRepository.findById(safeId)
                .orElseThrow(() -> new IllegalArgumentException("Task not found"));
        if (!task.getFarmPlot().getUser().getId().equals(user.getId())) {
            throw new SecurityException("Not allowed to modify another farmer's task");
        }
        task.setCompleted(!Boolean.TRUE.equals(task.getCompleted()));
        return calendarTaskRepository.save(task);
    }

    @Transactional
    public void deletePlot(User user, Long plotId) {
        FarmPlot plot = farmPlotRepository.findByIdAndUserId(plotId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Farm plot not found"));
        calendarTaskRepository.deleteByFarmPlotId(plot.getId());
        farmPlotRepository.delete(Objects.requireNonNull(plot));
    }

    private List<CalendarTask> applyWeatherShifts(FarmPlot plot, Map<String, Object> guard) {
        List<CalendarTask> tasks = calendarTaskRepository.findByFarmPlotIdOrderByStageOrderAsc(plot.getId());
        String sprayStatus = String.valueOf(guard.get("sprayStatus"));
        String fertStatus = String.valueOf(guard.get("fertilizerStatus"));
        LocalDate today = LocalDate.now();
        boolean dirty = false;

        for (CalendarTask task : tasks) {
            if (Boolean.TRUE.equals(task.getCompleted()) || task.getScheduledDate() == null) continue;
            boolean dueSoon = !task.getScheduledDate().isBefore(today.minusDays(1))
                    && !task.getScheduledDate().isAfter(today.plusDays(2));

            if (dueSoon && "SPRAY_SCOUT".equals(task.getTaskType()) && "RED".equals(sprayStatus)
                    && !Boolean.TRUE.equals(task.getWeatherShifted())) {
                task.setScheduledDate(task.getScheduledDate().plusDays(1));
                task.setWeatherShifted(true);
                task.setShiftReasonSw("Imesogezwa kiotomatiki siku 1: " + guard.get("sprayTitleSw"));
                task.setShiftReasonEn("Auto-shifted +1 day by Weather Guard: " + guard.get("sprayTitleEn"));
                dirty = true;
            } else if (dueSoon && "FERTILIZER".equals(task.getTaskType()) && "RED".equals(fertStatus)
                    && !Boolean.TRUE.equals(task.getWeatherShifted())) {
                task.setScheduledDate(task.getScheduledDate().plusDays(2));
                task.setWeatherShifted(true);
                task.setShiftReasonSw("Imesogezwa kiotomatiki siku 2 kulinda mbolea: " + guard.get("fertilizerAdviceSw"));
                task.setShiftReasonEn("Auto-shifted +2 days to protect fertilizer investment: " + guard.get("fertilizerAdviceEn"));
                dirty = true;
            }
        }
        if (dirty && tasks != null) {
            calendarTaskRepository.saveAll(tasks);
        }
        return tasks;
    }
}
