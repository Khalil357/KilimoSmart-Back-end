package com.khalil.kilimosmart.features.farmplot;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "calendar_tasks")
public class CalendarTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "farm_plot_id", nullable = false)
    @JsonIgnore
    private FarmPlot farmPlot;

    private Integer stageOrder;
    private String taskType;

    @Column(nullable = false)
    private String titleSw;

    @Column(nullable = false)
    private String titleEn;

    @Column(length = 1000)
    private String descriptionSw;

    @Column(length = 1000)
    private String descriptionEn;

    @Column(length = 500)
    private String dosageSummary;

    private LocalDate scheduledDate;
    private Boolean weatherShifted = false;
    private String shiftReasonSw;
    private String shiftReasonEn;
    private Boolean completed = false;

    public CalendarTask() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public FarmPlot getFarmPlot() { return farmPlot; }
    public void setFarmPlot(FarmPlot farmPlot) { this.farmPlot = farmPlot; }

    public Integer getStageOrder() { return stageOrder; }
    public void setStageOrder(Integer stageOrder) { this.stageOrder = stageOrder; }

    public String getTaskType() { return taskType; }
    public void setTaskType(String taskType) { this.taskType = taskType; }

    public String getTitleSw() { return titleSw; }
    public void setTitleSw(String titleSw) { this.titleSw = titleSw; }

    public String getTitleEn() { return titleEn; }
    public void setTitleEn(String titleEn) { this.titleEn = titleEn; }

    public String getDescriptionSw() { return descriptionSw; }
    public void setDescriptionSw(String descriptionSw) { this.descriptionSw = descriptionSw; }

    public String getDescriptionEn() { return descriptionEn; }
    public void setDescriptionEn(String descriptionEn) { this.descriptionEn = descriptionEn; }

    public String getDosageSummary() { return dosageSummary; }
    public void setDosageSummary(String dosageSummary) { this.dosageSummary = dosageSummary; }

    public LocalDate getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }

    public Boolean getWeatherShifted() { return weatherShifted; }
    public void setWeatherShifted(Boolean weatherShifted) { this.weatherShifted = weatherShifted; }

    public String getShiftReasonSw() { return shiftReasonSw; }
    public void setShiftReasonSw(String shiftReasonSw) { this.shiftReasonSw = shiftReasonSw; }

    public String getShiftReasonEn() { return shiftReasonEn; }
    public void setShiftReasonEn(String shiftReasonEn) { this.shiftReasonEn = shiftReasonEn; }

    public Boolean getCompleted() { return completed; }
    public void setCompleted(Boolean completed) { this.completed = completed; }
}
