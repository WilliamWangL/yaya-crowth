package com.yaya.growth.growth;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * 生长标准与百分位估算。
 *
 * <p>V1.0 使用 WHO 2006 0-24 月龄中位数与标准差近似表（按月线性插值）。
 * 正式上线前应导入官方 LMS 参数并按 L/M/S 公式计算，本实现仅用于联调与演示。</p>
 */
public final class GrowthStandard {

    public static final String VERSION = "WHO2006";
    public static final String METHOD = "MEDIAN_SD_APPROX";
    public static final double MAX_MONTHS = 24.0;

    private static final double[] BOY_HEIGHT = {
            49.9, 54.7, 58.4, 61.4, 63.9, 65.9, 67.6, 69.2, 70.6, 72.0, 73.3, 74.5, 75.7,
            76.9, 78.0, 79.1, 80.2, 81.2, 82.3, 83.2, 84.2, 85.1, 86.0, 86.9, 87.8};
    private static final double[] GIRL_HEIGHT = {
            49.1, 53.7, 57.1, 59.8, 62.1, 64.0, 65.7, 67.3, 68.7, 70.1, 71.5, 72.8, 74.0,
            75.2, 76.4, 77.5, 78.6, 79.7, 80.7, 81.7, 82.7, 83.7, 84.6, 85.5, 86.4};
    private static final double[] BOY_WEIGHT = {
            3.3, 4.5, 5.6, 6.4, 7.0, 7.5, 7.9, 8.3, 8.6, 8.9, 9.2, 9.4, 9.6,
            9.9, 10.1, 10.3, 10.5, 10.7, 10.9, 11.1, 11.3, 11.5, 11.8, 12.0, 12.2};
    private static final double[] GIRL_WEIGHT = {
            3.2, 4.2, 5.1, 5.8, 6.4, 6.9, 7.3, 7.6, 7.9, 8.2, 8.5, 8.7, 8.9,
            9.2, 9.4, 9.6, 9.8, 10.0, 10.2, 10.4, 10.6, 10.9, 11.1, 11.3, 11.5};
    private static final double[] BOY_HEAD = {
            34.5, 37.3, 39.1, 40.5, 41.6, 42.6, 43.3, 44.0, 44.5, 45.0, 45.4, 45.8, 46.1,
            46.4, 46.6, 46.9, 47.1, 47.3, 47.5, 47.7, 47.9, 48.1, 48.3, 48.5, 48.6};
    private static final double[] GIRL_HEAD = {
            33.9, 36.5, 38.3, 39.5, 40.6, 41.5, 42.2, 42.8, 43.4, 43.8, 44.2, 44.6, 45.0,
            45.2, 45.5, 45.7, 45.9, 46.1, 46.3, 46.5, 46.7, 46.9, 47.0, 47.2, 47.4};

    private GrowthStandard() {
    }

    public static boolean applicable(double ageMonths) {
        return ageMonths >= 0 && ageMonths <= MAX_MONTHS;
    }

    public static Result calculate(String gender, String indicator, double ageMonths, double value) {
        if (!applicable(ageMonths)) {
            return new Result(indicator, value, null, null, null, null, "NOT_APPLICABLE", null, null, null);
        }
        boolean boy = "BOY".equalsIgnoreCase(gender);
        double median;
        double sd;
        switch (indicator) {
            case "HEIGHT" -> {
                median = interpolate(boy ? BOY_HEIGHT : GIRL_HEIGHT, ageMonths);
                sd = (boy ? 1.9 : 1.8) + (boy ? 1.4 : 1.4) * (ageMonths / MAX_MONTHS);
            }
            case "WEIGHT" -> {
                median = interpolate(boy ? BOY_WEIGHT : GIRL_WEIGHT, ageMonths);
                sd = 0.45 + 0.0375 * ageMonths;
            }
            case "HEAD" -> {
                median = interpolate(boy ? BOY_HEAD : GIRL_HEAD, ageMonths);
                sd = 1.15 + 0.2 * (ageMonths / MAX_MONTHS);
            }
            default -> throw new IllegalArgumentException("unknown indicator: " + indicator);
        }
        if (sd <= 0) {
            return new Result(indicator, value, null, null, round(median, 2), null, "NOT_APPLICABLE", null, null, null);
        }
        double z = (value - median) / sd;
        double percentile = clamp(normalCdf(z) * 100, 0.1, 99.9);
        String level = levelOf(percentile);
        double p3 = median + zOf(0.03) * sd;
        double p97 = median + zOf(0.97) * sd;
        return new Result(indicator, value, round(z, 3), round(percentile, 2), round(median, 2), round(sd, 3),
                "DONE", level, round(p3, 2), round(p97, 2));
    }

    private static String levelOf(double percentile) {
        if (percentile < 3) {
            return "LOW";
        }
        if (percentile < 15) {
            return "LOW_NORMAL";
        }
        if (percentile <= 85) {
            return "NORMAL";
        }
        if (percentile <= 97) {
            return "HIGH_NORMAL";
        }
        return "HIGH";
    }

    private static double interpolate(double[] values, double months) {
        double capped = Math.min(months, MAX_MONTHS);
        int low = (int) Math.floor(capped);
        int high = Math.min(low + 1, (int) MAX_MONTHS);
        double ratio = capped - low;
        return values[low] + (values[high] - values[low]) * ratio;
    }

    /** 正态分布 CDF，使用 Abramowitz-Stegun 误差函数近似。 */
    static double normalCdf(double z) {
        return 0.5 * (1 + erf(z / Math.sqrt(2)));
    }

    static double erf(double x) {
        double sign = x < 0 ? -1 : 1;
        double ax = Math.abs(x);
        double t = 1 / (1 + 0.3275911 * ax);
        double y = 1 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t
                + 0.254829592) * t * Math.exp(-ax * ax);
        return sign * y;
    }

    private static double zOf(double probability) {
        // 常用分位点直接查表，避免反函数实现
        if (probability < 0.05) {
            return -1.8807936;
        }
        if (probability < 0.5) {
            return -1.0364334;
        }
        if (probability < 0.85) {
            return 0.0;
        }
        return 1.8807936;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static BigDecimal round(double value, int scale) {
        return BigDecimal.valueOf(value).setScale(scale, RoundingMode.HALF_UP);
    }

    public record Result(String indicator, double value, BigDecimal zScore, BigDecimal percentile,
                         BigDecimal median, BigDecimal sd, String status, String level,
                         BigDecimal p3, BigDecimal p97) {
    }

    public static BigDecimal toDecimal(Double value) {
        return value == null ? null : BigDecimal.valueOf(value).round(new MathContext(6));
    }
}
