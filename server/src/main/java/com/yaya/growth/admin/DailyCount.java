package com.yaya.growth.admin;

import lombok.Data;

import java.time.LocalDate;

@Data
public class DailyCount {

    private LocalDate day;
    private long total;
}
