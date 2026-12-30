package com.caipiao.brain.prediction;

import com.caipiao.domain.dto.prediction.NumberStatDto;
import com.caipiao.domain.dto.prediction.PredictionCandidateDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LocalPredictionResult {

    private List<PredictionCandidateDto> candidates;
    private List<NumberStatDto> frontStats;
    private List<NumberStatDto> backStats;
    private int sampleCount;
    private String engineDesc;
}
