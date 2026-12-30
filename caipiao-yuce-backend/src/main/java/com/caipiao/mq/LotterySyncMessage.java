package com.caipiao.mq;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LotterySyncMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    private String lotteryType;
    private int fetched;
    private int inserted;
    private int updated;
    private boolean success;
    private String syncedAt;
}
