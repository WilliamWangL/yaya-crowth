package com.yaya.growth.baby;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yaya.growth.baby.mapper.BabyProfileMapper;
import com.yaya.growth.common.BizException;
import com.yaya.growth.common.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class BabyService {

    private final BabyProfileMapper babyMapper;

    public BabyService(BabyProfileMapper babyMapper) {
        this.babyMapper = babyMapper;
    }

    public List<BabyProfile> listOwned(long userId) {
        return babyMapper.selectList(Wrappers.<BabyProfile>lambdaQuery()
                .eq(BabyProfile::getUserId, userId)
                .orderByAsc(BabyProfile::getId));
    }

    /**
     * 所有宝宝资源必须校验归属，不能只凭 babyId 查询。
     */
    public BabyProfile requireOwned(long babyId, long userId) {
        BabyProfile baby = babyMapper.selectById(babyId);
        if (baby == null) {
            throw BizException.notFound("宝宝档案不存在");
        }
        if (!baby.getUserId().equals(userId)) {
            throw BizException.forbidden("无权访问该宝宝档案");
        }
        return baby;
    }

    @Transactional
    public BabyProfile create(long userId, BabyCommand command) {
        BabyProfile baby = new BabyProfile();
        baby.setUserId(userId);
        apply(baby, command);
        babyMapper.insert(baby);
        return babyMapper.selectById(baby.getId());
    }

    @Transactional
    public BabyProfile update(long babyId, long userId, BabyCommand command) {
        BabyProfile baby = requireOwned(babyId, userId);
        apply(baby, command);
        babyMapper.updateById(baby);
        return babyMapper.selectById(babyId);
    }

    private void apply(BabyProfile baby, BabyCommand command) {
        if (command.birthday() != null && command.birthday().isAfter(LocalDate.now())) {
            throw new BizException(ErrorCode.OUT_OF_RANGE, "生日不能晚于今天");
        }
        baby.setNickname(command.nickname());
        baby.setGender(command.gender());
        baby.setBirthday(command.birthday());
        baby.setBirthHeightCm(command.birthHeightCm());
        baby.setBirthWeightKg(command.birthWeightKg());
        baby.setFatherHeightCm(command.fatherHeightCm());
        baby.setMotherHeightCm(command.motherHeightCm());
        baby.setRelation(command.relation());
        if (command.avatarUrl() != null) {
            baby.setAvatarUrl(command.avatarUrl());
        }
    }

    public static BabyView toView(BabyProfile baby) {
        LocalDate today = LocalDate.now();
        long ageDays = Math.max(0, ChronoUnit.DAYS.between(baby.getBirthday(), today));
        Period period = Period.between(baby.getBirthday(), today);
        int ageMonths = period.getYears() * 12 + period.getMonths();
        return new BabyView(baby.getId(), baby.getNickname(), baby.getGender(), baby.getBirthday(),
                baby.getBirthHeightCm(), baby.getBirthWeightKg(), baby.getFatherHeightCm(),
                baby.getMotherHeightCm(), baby.getRelation(), baby.getAvatarUrl(),
                ageDays, ageMonths);
    }

    public record BabyCommand(String nickname, String gender, LocalDate birthday,
                              BigDecimal birthHeightCm, BigDecimal birthWeightKg,
                              BigDecimal fatherHeightCm, BigDecimal motherHeightCm,
                              String relation, String avatarUrl) {
    }

    public record BabyView(Long id, String nickname, String gender, LocalDate birthday,
                           BigDecimal birthHeightCm, BigDecimal birthWeightKg,
                           BigDecimal fatherHeightCm, BigDecimal motherHeightCm,
                           String relation, String avatarUrl, long ageDays, int ageMonths) {
    }
}
