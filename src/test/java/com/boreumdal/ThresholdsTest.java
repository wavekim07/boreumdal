package com.boreumdal;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import com.boreumdal.service.MoonRules;
import com.boreumdal.service.Thresholds;

/** 진입 점수 = max(최소 인원, ⌈잠재 응원자 × 비율⌉) 검증 (비율 5%, 최소 3명 기준) */
class ThresholdsTest {

    @Test
    void 규칙값_확인() {
        assertEquals(5, MoonRules.CHEER_PERCENT);
        assertEquals(3, MoonRules.MIN_CHEERERS);
    }

    @Test
    void 잠재응원자가_적으면_최소인원() {
        assertEquals(3, Thresholds.entryFor(0));
        assertEquals(3, Thresholds.entryFor(2));
        assertEquals(3, Thresholds.entryFor(40));   // 40 × 5% = 2 → 최소 3
        assertEquals(3, Thresholds.entryFor(60));   // 60 × 5% = 3
    }

    @Test
    void 비율_올림() {
        assertEquals(4, Thresholds.entryFor(61));   // 3.05 → 4
        assertEquals(10, Thresholds.entryFor(200)); // 정확히 10, 실수 오차로 11이 되면 안 됨
        assertEquals(100, Thresholds.entryFor(2000));
        assertEquals(1007, Thresholds.entryFor(20132));
    }

    @Test
    void 단계별_계산_예시() {
        Thresholds t = Thresholds.fromAudience(40, 200, 2000);
        assertEquals(0.0, t.entry(1));
        assertEquals(3.0, t.entry(2));
        assertEquals(10.0, t.entry(3));
        assertEquals(100.0, t.entry(4));
    }

    @Test
    void 회원이_적어도_단계마다_최소인원만큼_더_필요() {
        // 시험에서 발견: 잠재 응원자 3/4/4명이면 기준이 모두 3점 → 응원 3개로 보름달이 되던 문제
        Thresholds t = Thresholds.fromAudience(3, 4, 4);
        assertEquals(3.0, t.half());
        assertEquals(6.0, t.gibbous());
        assertEquals(9.0, t.full());
        // 회원이 많으면 비율이 더 크므로 그대로
        Thresholds big = Thresholds.fromAudience(338, 2113, 20133);
        assertEquals(17.0, big.half());
        assertEquals(106.0, big.gibbous());
        assertEquals(1007.0, big.full());
    }

    @Test
    void 잘못된_값_거부() {
        assertThrows(IllegalArgumentException.class, () -> Thresholds.entryFor(-1));
        assertThrows(IllegalArgumentException.class, () -> new Thresholds(0, 10, 100));
        assertThrows(IllegalArgumentException.class, () -> new Thresholds(3, 3, 3));
        assertThrows(IllegalArgumentException.class, () -> Thresholds.fromAudience(1, 1, 1).entry(5));
    }
}
