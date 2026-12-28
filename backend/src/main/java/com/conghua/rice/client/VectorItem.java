package com.conghua.rice.client;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class VectorItem {

    private Long id;
    private List<Double> vector;
}
