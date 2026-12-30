package com.caipiao.lottery;

import com.caipiao.common.exception.BusinessException;
import com.caipiao.common.response.ResultCode;
import lombok.Getter;

import java.util.Locale;

@Getter
public enum LotteryType {

    SSQ("SSQ", "双色球", "红球", "蓝球", 6, 33, 1, 16,
            "每周二、四、日开奖；红球 33 选 6，蓝球 16 选 1"),
    DLT("DLT", "超级大乐透", "前区", "后区", 5, 35, 2, 12,
            "每周一、三、六开奖；前区 35 选 5，后区 12 选 2");

    private final String code;
    private final String displayName;
    private final String frontLabel;
    private final String backLabel;
    private final int frontCount;
    private final int frontMax;
    private final int backCount;
    private final int backMax;
    private final String description;

    LotteryType(
            String code,
            String displayName,
            String frontLabel,
            String backLabel,
            int frontCount,
            int frontMax,
            int backCount,
            int backMax,
            String description
    ) {
        this.code = code;
        this.displayName = displayName;
        this.frontLabel = frontLabel;
        this.backLabel = backLabel;
        this.frontCount = frontCount;
        this.frontMax = frontMax;
        this.backCount = backCount;
        this.backMax = backMax;
        this.description = description;
    }

    public static LotteryType fromCode(String code) {
        if (code == null || code.isBlank()) {
            throw new BusinessException(ResultCode.LOTTERY_TYPE_NOT_SUPPORTED.getCode(), "彩票类型不能为空，支持 SSQ / DLT");
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        for (LotteryType type : values()) {
            if (type.code.equals(normalized)) {
                return type;
            }
        }
        throw new BusinessException(ResultCode.LOTTERY_TYPE_NOT_SUPPORTED.getCode(), "不支持的彩票类型: " + code);
    }
}
