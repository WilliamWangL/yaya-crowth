package com.yaya.growth.growth;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yaya.growth.baby.BabyProfile;
import com.yaya.growth.baby.BabyService;
import com.yaya.growth.common.BizException;
import com.yaya.growth.common.ErrorCode;
import com.yaya.growth.common.PageResult;
import com.yaya.growth.growth.mapper.GrowthPercentileMapper;
import com.yaya.growth.growth.mapper.GrowthRecordMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class GrowthService {

    private static final double DAYS_PER_MONTH = 30.4375;

    private final GrowthRecordMapper recordMapper;
    private final GrowthPercentileMapper percentileMapper;
    private final BabyService babyService;

    public GrowthService(GrowthRecordMapper recordMapper,
                         GrowthPercentileMapper percentileMapper,
                         BabyService babyService) {
        this.recordMapper = recordMapper;
        this.percentileMapper = percentileMapper;
        this.babyService = babyService;
    }

    @Transactional
    public CreateResult create(long babyId, long userId, Command command) {
        BabyProfile baby = babyService.requireOwned(babyId, userId);
        validate(command);
        GrowthRecord record = new GrowthRecord();
        record.setBabyId(babyId);
        apply(record, command);
        recordMapper.insert(record);
        List<GrowthStandard.Result> results = computeAndSave(baby, record);
        long ageDays = ageDays(baby, record.getMeasuredAt());
        return new CreateResult(record.getId(), ageDays, results.stream().map(this::toPercentileView).toList());
    }

    public PageResult<RecordView> list(long babyId, long userId, String indicator, int page, int pageSize) {
        BabyProfile baby = babyService.requireOwned(babyId, userId);
        String column = normalizeIndicator(indicator);
        var query = Wrappers.<GrowthRecord>lambdaQuery()
                .eq(GrowthRecord::getBabyId, babyId)
                .orderByDesc(GrowthRecord::getMeasuredAt)
                .orderByDesc(GrowthRecord::getId);
        if (column != null) {
            switch (column) {
                case "HEIGHT" -> query.isNotNull(GrowthRecord::getHeightCm);
                case "WEIGHT" -> query.isNotNull(GrowthRecord::getWeightKg);
                case "HEAD" -> query.isNotNull(GrowthRecord::getHeadCircumferenceCm);
                default -> { }
            }
        }
        IPage<GrowthRecord> result = recordMapper.selectPage(new Page<>(page, pageSize), query);
        List<RecordView> views = result.getRecords().stream().map(record -> toView(baby, record)).toList();
        return PageResult.of(views, result.getCurrent(), result.getSize(), result.getTotal());
    }

    @Transactional
    public RecordView update(long recordId, long userId, Command command) {
        GrowthRecord record = requireRecord(recordId, userId);
        BabyProfile baby = babyService.requireOwned(record.getBabyId(), userId);
        validate(command);
        apply(record, command);
        recordMapper.updateById(record);
        percentileMapper.delete(Wrappers.<GrowthPercentile>lambdaQuery()
                .eq(GrowthPercentile::getRecordId, recordId));
        computeAndSave(baby, record);
        return toView(baby, recordMapper.selectById(recordId));
    }

    @Transactional
    public void delete(long recordId, long userId) {
        GrowthRecord record = requireRecord(recordId, userId);
        recordMapper.deleteById(record.getId());
        percentileMapper.delete(Wrappers.<GrowthPercentile>lambdaQuery()
                .eq(GrowthPercentile::getRecordId, recordId));
    }

    public PercentileView percentile(long babyId, long userId, String indicator, LocalDate measuredAt) {
        BabyProfile baby = babyService.requireOwned(babyId, userId);
        String normalized = normalizeIndicatorRequired(indicator);
        GrowthRecord record;
        if (measuredAt == null) {
            record = recordMapper.selectOne(Wrappers.<GrowthRecord>lambdaQuery()
                    .eq(GrowthRecord::getBabyId, babyId)
                    .orderByDesc(GrowthRecord::getMeasuredAt)
                    .orderByDesc(GrowthRecord::getId)
                    .last("LIMIT 1"));
        } else {
            record = recordMapper.selectOne(Wrappers.<GrowthRecord>lambdaQuery()
                    .eq(GrowthRecord::getBabyId, babyId)
                    .eq(GrowthRecord::getMeasuredAt, measuredAt)
                    .orderByDesc(GrowthRecord::getId)
                    .last("LIMIT 1"));
        }
        if (record == null) {
            throw BizException.notFound("暂无成长记录");
        }
        BigDecimal value = valueOf(record, normalized);
        if (value == null) {
            throw BizException.notFound("该记录未填写" + indicatorName(normalized));
        }
        double ageMonths = ageMonths(baby, record.getMeasuredAt());
        GrowthStandard.Result result = GrowthStandard.calculate(baby.getGender(), normalized, ageMonths,
                value.doubleValue());
        PercentileView view = toPercentileView(result);
        return new PercentileView(view.indicator(), view.value(), view.zScore(), view.percentile(),
                view.median(), view.sd(), view.p3(), view.p97(), view.status(), view.level(),
                view.standardVersion(), view.method(), record.getId(), record.getMeasuredAt(),
                ageDays(baby, record.getMeasuredAt()), ageMonths);
    }

    public ChartView chart(long babyId, long userId, String indicator, int months) {
        BabyProfile baby = babyService.requireOwned(babyId, userId);
        String normalized = normalizeIndicatorRequired(indicator);
        LocalDate from = LocalDate.now().minusMonths(Math.max(1, months));
        List<GrowthRecord> records = recordMapper.selectList(Wrappers.<GrowthRecord>lambdaQuery()
                .eq(GrowthRecord::getBabyId, babyId)
                .ge(GrowthRecord::getMeasuredAt, from)
                .orderByAsc(GrowthRecord::getMeasuredAt)
                .orderByAsc(GrowthRecord::getId));
        List<ChartPoint> points = new ArrayList<>();
        for (GrowthRecord record : records) {
            BigDecimal value = valueOf(record, normalized);
            if (value == null) {
                continue;
            }
            double ageMonths = ageMonths(baby, record.getMeasuredAt());
            GrowthStandard.Result result = GrowthStandard.calculate(baby.getGender(), normalized, ageMonths,
                    value.doubleValue());
            points.add(new ChartPoint(record.getId(), record.getMeasuredAt(), value,
                    result.percentile(), result.median(), result.p3(), result.p97(), null));
        }
        ChartPoint latest = points.isEmpty() ? null : points.get(points.size() - 1);
        return new ChartView(normalized, GrowthStandard.VERSION, points, latest);
    }

    private List<GrowthStandard.Result> computeAndSave(BabyProfile baby, GrowthRecord record) {
        List<GrowthStandard.Result> results = new ArrayList<>();
        double ageMonths = ageMonths(baby, record.getMeasuredAt());
        saveResult(record, baby, "HEIGHT", record.getHeightCm(), ageMonths, results);
        saveResult(record, baby, "WEIGHT", record.getWeightKg(), ageMonths, results);
        saveResult(record, baby, "HEAD", record.getHeadCircumferenceCm(), ageMonths, results);
        return results;
    }

    private void saveResult(GrowthRecord record, BabyProfile baby, String indicator, BigDecimal value,
                            double ageMonths, List<GrowthStandard.Result> results) {
        if (value == null) {
            return;
        }
        GrowthStandard.Result result = GrowthStandard.calculate(baby.getGender(), indicator, ageMonths,
                value.doubleValue());
        GrowthPercentile entity = new GrowthPercentile();
        entity.setRecordId(record.getId());
        entity.setIndicator(indicator);
        entity.setValue(value);
        entity.setZScore(result.zScore());
        entity.setPercentile(result.percentile());
        entity.setStandardVersion(GrowthStandard.VERSION);
        entity.setMethod(GrowthStandard.METHOD);
        entity.setStatus(result.status());
        percentileMapper.insert(entity);
        results.add(result);
    }

    private RecordView toView(BabyProfile baby, GrowthRecord record) {
        double ageMonths = ageMonths(baby, record.getMeasuredAt());
        List<PercentileView> percentiles = new ArrayList<>();
        addPercentile(percentiles, baby, record, "HEIGHT", record.getHeightCm(), ageMonths);
        addPercentile(percentiles, baby, record, "WEIGHT", record.getWeightKg(), ageMonths);
        addPercentile(percentiles, baby, record, "HEAD", record.getHeadCircumferenceCm(), ageMonths);
        return new RecordView(record.getId(), record.getMeasuredAt(), record.getMeasurementType(),
                record.getHeightCm(), record.getWeightKg(), record.getHeadCircumferenceCm(),
                record.getRemark(), record.getRecorder(), record.getSource(), record.getCreatedAt(),
                ageDays(baby, record.getMeasuredAt()), percentiles);
    }

    private void addPercentile(List<PercentileView> target, BabyProfile baby, GrowthRecord record,
                               String indicator, BigDecimal value, double ageMonths) {
        if (value == null) {
            return;
        }
        GrowthStandard.Result result = GrowthStandard.calculate(baby.getGender(), indicator, ageMonths,
                value.doubleValue());
        PercentileView view = toPercentileView(result);
        target.add(new PercentileView(view.indicator(), view.value(), view.zScore(), view.percentile(),
                view.median(), view.sd(), view.p3(), view.p97(), view.status(), view.level(),
                view.standardVersion(), view.method(), record.getId(), record.getMeasuredAt(),
                ageDays(baby, record.getMeasuredAt()), ageMonths));
    }

    private PercentileView toPercentileView(GrowthStandard.Result result) {
        return new PercentileView(result.indicator(), BigDecimal.valueOf(result.value()), result.zScore(),
                result.percentile(), result.median(), result.sd(), result.p3(), result.p97(),
                result.status(), result.level(), GrowthStandard.VERSION, GrowthStandard.METHOD,
                null, null, 0, 0);
    }

    private GrowthRecord requireRecord(long recordId, long userId) {
        GrowthRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw BizException.notFound("成长记录不存在");
        }
        babyService.requireOwned(record.getBabyId(), userId);
        return record;
    }

    private void validate(Command command) {
        if (command.measuredAt() == null) {
            throw BizException.badRequest("测量日期不能为空");
        }
        if (command.measuredAt().isAfter(LocalDate.now())) {
            throw new BizException(ErrorCode.OUT_OF_RANGE, "测量日期不能晚于今天");
        }
        if (command.heightCm() == null && command.weightKg() == null && command.headCircumferenceCm() == null) {
            throw BizException.badRequest("至少填写一项测量值");
        }
        if (command.heightCm() != null
                && (command.heightCm().doubleValue() < 20 || command.heightCm().doubleValue() > 120)) {
            throw new BizException(ErrorCode.OUT_OF_RANGE, "身高应在 20-120cm");
        }
        if (command.weightKg() != null
                && (command.weightKg().doubleValue() < 1 || command.weightKg().doubleValue() > 40)) {
            throw new BizException(ErrorCode.OUT_OF_RANGE, "体重应在 1-40kg");
        }
        if (command.headCircumferenceCm() != null
                && (command.headCircumferenceCm().doubleValue() < 20
                || command.headCircumferenceCm().doubleValue() > 60)) {
            throw new BizException(ErrorCode.OUT_OF_RANGE, "头围应在 20-60cm");
        }
        if (command.measurementType() != null
                && !"LYING_LENGTH".equals(command.measurementType())
                && !"STANDING_HEIGHT".equals(command.measurementType())) {
            throw BizException.badRequest("测量方式仅支持 LYING_LENGTH/STANDING_HEIGHT");
        }
    }

    private void apply(GrowthRecord record, Command command) {
        record.setMeasuredAt(command.measuredAt());
        record.setMeasurementType(command.measurementType() == null ? "LYING_LENGTH" : command.measurementType());
        record.setHeightCm(command.heightCm());
        record.setWeightKg(command.weightKg());
        record.setHeadCircumferenceCm(command.headCircumferenceCm());
        record.setRemark(command.remark());
        record.setRecorder(command.recorder());
        record.setSource(command.source() == null ? "SELF" : command.source());
    }

    private long ageDays(BabyProfile baby, LocalDate date) {
        return Math.max(0, ChronoUnit.DAYS.between(baby.getBirthday(), date));
    }

    private double ageMonths(BabyProfile baby, LocalDate date) {
        return ageDays(baby, date) / DAYS_PER_MONTH;
    }

    private BigDecimal valueOf(GrowthRecord record, String indicator) {
        return switch (indicator) {
            case "HEIGHT" -> record.getHeightCm();
            case "WEIGHT" -> record.getWeightKg();
            case "HEAD" -> record.getHeadCircumferenceCm();
            default -> null;
        };
    }

    private String normalizeIndicator(String indicator) {
        if (indicator == null || indicator.isBlank()) {
            return null;
        }
        return normalizeIndicatorRequired(indicator);
    }

    private String normalizeIndicatorRequired(String indicator) {
        String normalized = indicator == null ? "" : indicator.trim().toUpperCase();
        return switch (normalized) {
            case "HEIGHT", "WEIGHT", "HEAD" -> normalized;
            default -> throw BizException.badRequest("指标仅支持 HEIGHT/WEIGHT/HEAD");
        };
    }

    private String indicatorName(String indicator) {
        return switch (indicator) {
            case "HEIGHT" -> "身高";
            case "WEIGHT" -> "体重";
            case "HEAD" -> "头围";
            default -> indicator;
        };
    }

    public record Command(LocalDate measuredAt, String measurementType, BigDecimal heightCm,
                          BigDecimal weightKg, BigDecimal headCircumferenceCm, String remark,
                          String recorder, String source) {
    }

    public record CreateResult(Long recordId, long ageDays, List<PercentileView> percentiles) {
    }

    public record RecordView(Long id, LocalDate measuredAt, String measurementType, BigDecimal heightCm,
                             BigDecimal weightKg, BigDecimal headCircumferenceCm, String remark,
                             String recorder, String source, java.time.LocalDateTime createdAt,
                             long ageDays, List<PercentileView> percentiles) {
    }

    public record PercentileView(String indicator, BigDecimal value, BigDecimal zScore, BigDecimal percentile,
                                 BigDecimal median, BigDecimal sd, BigDecimal p3, BigDecimal p97,
                                 String status, String level, String standardVersion, String method,
                                 Long recordId, LocalDate measuredAt, long ageDays, double ageMonths) {
    }

    public record ChartPoint(Long recordId, LocalDate measuredAt, BigDecimal value, BigDecimal percentile,
                             BigDecimal median, BigDecimal p3, BigDecimal p97, String level) {
    }

    public record ChartView(String indicator, String standardVersion, List<ChartPoint> points,
                            ChartPoint latest) {
    }
}
