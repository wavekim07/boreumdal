package com.boreumdal;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.boreumdal.model.Region;
import com.boreumdal.service.ReachCalculator;

/** 가까운 동부터 누적 인구로 단계 범위를 나누는 규칙 검증 (가상 동 데이터) */
class ReachCalculatorTest {

    private Region dong(String code, double x, int pop) {
        Region r = new Region();
        r.setRegionCode(code);
        r.setXCoor(x);
        r.setYCoor(0);
        r.setPopulation(pop);
        return r;
    }

    @Test
    void 누적인구로_단계를_나눔() {
        List<Region> all = new ArrayList<>();
        Region origin = dong("A", 0, 50_000);
        all.add(origin);
        all.add(dong("B", 1000, 100_000));      // 누적 15만 → 반달
        all.add(dong("C", 2000, 100_000));      // 누적 25만: 20만을 넘긴 동까지 반달
        all.add(dong("D", 3000, 1_000_000));    // 누적 125만 → 차오르는 달
        all.add(dong("E", 4000, 800_000));      // 누적 205만: 200만을 넘긴 동까지 차오르는 달
        all.add(dong("F", 5000, 10_000));       // 범위 밖

        List<ReachCalculator.Row> rows = new ReachCalculator().calculate(origin, all);
        assertEquals(5, rows.size());
        assertEquals(List.of("A", "B", "C", "D", "E"), rows.stream().map(ReachCalculator.Row::regionCode).toList());
        assertEquals(List.of(1, 2, 2, 3, 3), rows.stream().map(ReachCalculator.Row::reachStage).toList());
        assertEquals(List.of(1, 2, 3, 4, 5), rows.stream().map(ReachCalculator.Row::rank).toList());
        assertEquals(2_050_000, rows.get(4).cumulativePopulation());
    }

    @Test
    void 거리가_같으면_코드순() {
        List<Region> all = new ArrayList<>();
        Region origin = dong("M", 0, 10);
        all.add(origin);
        all.add(dong("Z", 100, 1_000_000));
        all.add(dong("B", -100, 1_000_000));
        List<ReachCalculator.Row> rows = new ReachCalculator().calculate(origin, all);
        assertEquals("B", rows.get(1).regionCode());
    }

    @Test
    void 전국인구가_부족하면_있는_만큼만() {
        List<Region> all = List.of(dong("A", 0, 10), dong("B", 1, 20));
        List<ReachCalculator.Row> rows = new ReachCalculator().calculate(all.get(0), all);
        assertEquals(2, rows.size());
        assertEquals(2, rows.get(1).reachStage());
    }
}
