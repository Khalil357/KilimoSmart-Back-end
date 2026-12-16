package com.khalil.kilimosmart.features.agronomy;

public record CaseVerifiedEvent(
        Long caseId,
        String farmerName,
        String farmerPhone,
        String region,
        String cropName,
        String diagnosisSw,
        String expertName,
        String expertReply
) {}
