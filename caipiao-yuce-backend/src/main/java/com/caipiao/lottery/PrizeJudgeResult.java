package com.caipiao.lottery;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrizeJudgeResult {

    private int matchedFront;
    private int matchedBack;
    private boolean won;
    private String prizeLevel;
    private String prizeRule;
}
