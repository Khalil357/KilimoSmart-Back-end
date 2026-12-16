package com.khalil.kilimosmart.features.agronomy;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.khalil.kilimosmart.features.auth.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "diagnosis_cases")
public class DiagnosisCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "farmer_id", nullable = false)
    @JsonIgnore
    private User farmer;

    private String farmerName;
    private String farmerPhone;
    private String region;
    private String cropName;

    @Column(nullable = false)
    private String caseType = "CROP_DIAGNOSIS";

    @Column(length = 1200)
    private String farmerNotes;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String imageThumbnail;

    private String aiProviderUsed;
    private String diagnosisNameSw;
    private String diagnosisNameEn;
    private String category;
    private Integer confidenceScore;
    private String severity;

    @Column(length = 1500)
    private String summarySw;

    @Column(length = 1500)
    private String summaryEn;

    @Column(length = 1500)
    private String organicActionSw;

    @Column(length = 1500)
    private String organicActionEn;

    @Column(length = 1500)
    private String verifiedChemicalSw;

    @Column(length = 1500)
    private String verifiedChemicalEn;

    @Column(length = 600)
    private String bombaDosageAndPhi;

    @Column(length = 1000)
    private String safetyOrFakeWarningSw;

    @Column(length = 1000)
    private String safetyOrFakeWarningEn;

    @Column(length = 600)
    private String sprayWeatherAdvisorySw;

    @Column(length = 600)
    private String citations;

    @Column(nullable = false)
    private String status = "AI_RESOLVED";

    @Column(length = 1500)
    private String expertReply;

    private String reviewedByExpert;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public DiagnosisCase() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getFarmer() { return farmer; }
    public void setFarmer(User farmer) { this.farmer = farmer; }

    public String getFarmerName() { return farmerName; }
    public void setFarmerName(String farmerName) { this.farmerName = farmerName; }

    public String getFarmerPhone() { return farmerPhone; }
    public void setFarmerPhone(String farmerPhone) { this.farmerPhone = farmerPhone; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getCropName() { return cropName; }
    public void setCropName(String cropName) { this.cropName = cropName; }

    public String getCaseType() { return caseType; }
    public void setCaseType(String caseType) { this.caseType = caseType; }

    public String getFarmerNotes() { return farmerNotes; }
    public void setFarmerNotes(String farmerNotes) { this.farmerNotes = farmerNotes; }

    public String getImageThumbnail() { return imageThumbnail; }
    public void setImageThumbnail(String imageThumbnail) { this.imageThumbnail = imageThumbnail; }

    public String getAiProviderUsed() { return aiProviderUsed; }
    public void setAiProviderUsed(String aiProviderUsed) { this.aiProviderUsed = aiProviderUsed; }

    public String getDiagnosisNameSw() { return diagnosisNameSw; }
    public void setDiagnosisNameSw(String diagnosisNameSw) { this.diagnosisNameSw = diagnosisNameSw; }

    public String getDiagnosisNameEn() { return diagnosisNameEn; }
    public void setDiagnosisNameEn(String diagnosisNameEn) { this.diagnosisNameEn = diagnosisNameEn; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public Integer getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(Integer confidenceScore) { this.confidenceScore = confidenceScore; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public String getSummarySw() { return summarySw; }
    public void setSummarySw(String summarySw) { this.summarySw = summarySw; }

    public String getSummaryEn() { return summaryEn; }
    public void setSummaryEn(String summaryEn) { this.summaryEn = summaryEn; }

    public String getOrganicActionSw() { return organicActionSw; }
    public void setOrganicActionSw(String organicActionSw) { this.organicActionSw = organicActionSw; }

    public String getOrganicActionEn() { return organicActionEn; }
    public void setOrganicActionEn(String organicActionEn) { this.organicActionEn = organicActionEn; }

    public String getVerifiedChemicalSw() { return verifiedChemicalSw; }
    public void setVerifiedChemicalSw(String verifiedChemicalSw) { this.verifiedChemicalSw = verifiedChemicalSw; }

    public String getVerifiedChemicalEn() { return verifiedChemicalEn; }
    public void setVerifiedChemicalEn(String verifiedChemicalEn) { this.verifiedChemicalEn = verifiedChemicalEn; }

    public String getBombaDosageAndPhi() { return bombaDosageAndPhi; }
    public void setBombaDosageAndPhi(String bombaDosageAndPhi) { this.bombaDosageAndPhi = bombaDosageAndPhi; }

    public String getSafetyOrFakeWarningSw() { return safetyOrFakeWarningSw; }
    public void setSafetyOrFakeWarningSw(String safetyOrFakeWarningSw) { this.safetyOrFakeWarningSw = safetyOrFakeWarningSw; }

    public String getSafetyOrFakeWarningEn() { return safetyOrFakeWarningEn; }
    public void setSafetyOrFakeWarningEn(String safetyOrFakeWarningEn) { this.safetyOrFakeWarningEn = safetyOrFakeWarningEn; }

    public String getSprayWeatherAdvisorySw() { return sprayWeatherAdvisorySw; }
    public void setSprayWeatherAdvisorySw(String sprayWeatherAdvisorySw) { this.sprayWeatherAdvisorySw = sprayWeatherAdvisorySw; }

    public String getCitations() { return citations; }
    public void setCitations(String citations) { this.citations = citations; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getExpertReply() { return expertReply; }
    public void setExpertReply(String expertReply) { this.expertReply = expertReply; }

    public String getReviewedByExpert() { return reviewedByExpert; }
    public void setReviewedByExpert(String reviewedByExpert) { this.reviewedByExpert = reviewedByExpert; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
