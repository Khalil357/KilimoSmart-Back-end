package com.khalil.kilimosmart.features.farmplot;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.khalil.kilimosmart.features.auth.User;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "farm_plots")
public class FarmPlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String region;

    private String districtWard;
    private Double latitude;
    private Double longitude;

    @Column(nullable = false)
    private Double sizeAcres = 1.0;

    private String soilType;
    private Double estimatedPh;
    private String soilAdvisorySw;
    private String soilAdvisoryEn;
    private Boolean irrigated = false;

    @Column(nullable = false)
    private String primaryCrop;

    private String intercrop;
    private LocalDate plantingDate;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public FarmPlot() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getDistrictWard() { return districtWard; }
    public void setDistrictWard(String districtWard) { this.districtWard = districtWard; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public Double getSizeAcres() { return sizeAcres; }
    public void setSizeAcres(Double sizeAcres) { this.sizeAcres = sizeAcres; }

    public String getSoilType() { return soilType; }
    public void setSoilType(String soilType) { this.soilType = soilType; }

    public Double getEstimatedPh() { return estimatedPh; }
    public void setEstimatedPh(Double estimatedPh) { this.estimatedPh = estimatedPh; }

    public String getSoilAdvisorySw() { return soilAdvisorySw; }
    public void setSoilAdvisorySw(String soilAdvisorySw) { this.soilAdvisorySw = soilAdvisorySw; }

    public String getSoilAdvisoryEn() { return soilAdvisoryEn; }
    public void setSoilAdvisoryEn(String soilAdvisoryEn) { this.soilAdvisoryEn = soilAdvisoryEn; }

    public Boolean getIrrigated() { return irrigated; }
    public void setIrrigated(Boolean irrigated) { this.irrigated = irrigated; }

    public String getPrimaryCrop() { return primaryCrop; }
    public void setPrimaryCrop(String primaryCrop) { this.primaryCrop = primaryCrop; }

    public String getIntercrop() { return intercrop; }
    public void setIntercrop(String intercrop) { this.intercrop = intercrop; }

    public LocalDate getPlantingDate() { return plantingDate; }
    public void setPlantingDate(LocalDate plantingDate) { this.plantingDate = plantingDate; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
