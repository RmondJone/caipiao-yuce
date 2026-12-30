package com.caipiao.brain.llm;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LlmChatResult {

    private boolean success;
    private String content;
    private String provider;
    private String model;
    private String baseUrl;
    private long elapsedMs;
    private String stopReason;
    private String error;
}
