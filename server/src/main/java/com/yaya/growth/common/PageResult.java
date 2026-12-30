package com.yaya.growth.common;

import com.baomidou.mybatisplus.core.metadata.IPage;

import java.util.List;

public record PageResult<T>(List<T> records, long page, long pageSize, long total) {

    public static <T> PageResult<T> of(IPage<T> page) {
        return new PageResult<>(page.getRecords(), page.getCurrent(), page.getSize(), page.getTotal());
    }

    public static <T> PageResult<T> of(List<T> records, long page, long pageSize, long total) {
        return new PageResult<>(records, page, pageSize, total);
    }
}
