package com.conghua.rice.dto;

import lombok.Data;

import java.util.List;

@Data
public class QaAnswerVO {

    private Long qaId;
    private String answer;
    private List<Citation> citations;
    private int aiLabel;
    private int safetyStatus;
    private boolean degraded;
}
