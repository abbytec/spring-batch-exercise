package com.abbytec.batch.application.ports.out;

import java.util.List;

import com.abbytec.batch.domain.models.RawProduct;

public interface RawProductReader {
    List<RawProduct> findPage(int page, int size);

    long count();
}
