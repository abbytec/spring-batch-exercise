package com.abbytec.batch.domain.models;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RawProduct {
    private String id;
    private String sku;
    private String name;
    private String price;
    private String category;
}
