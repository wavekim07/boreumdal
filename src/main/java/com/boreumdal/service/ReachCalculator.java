package com.boreumdal.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.boreumdal.model.Region;

/**
 * 글 하나가 단계별로 어느 동까지 보이는지 계산한다 (DB를 쓰지 않는 순수 계산).
 *
 * 규칙(설계 4.1): 작성 동에서 가까운 동부터 하나씩 통째로 더해, 누적 인구가 기준 이상이 되는 동까지가 그 단계 범위.
 * - 초승달(1): 작성 동 하나
 * - 반달(2): 누적 인구가 HALF_POPULATION(20만) 이상이 되는 동까지
 * - 차오르는 달(3): 누적 인구가 GIBBOUS_POPULATION(200만) 이상이 되는 동까지
 * - 보름달(4)은 전국이라 저장하지 않는다.
 * 거리가 같으면 지역 코드 순으로 정해 결과가 항상 같게 한다.
 */
public class ReachCalculator {

    /** 동 하나의 결과. reachStage = 이 동에서 처음 보이게 되는 단계 */
    public record Row(String regionCode, int reachStage, int rank, long cumulativePopulation) {
    }

    public List<Row> calculate(Region origin, List<Region> all) {
        List<Region> others = new ArrayList<>();
        for (Region r : all) {
            if (!r.getRegionCode().equals(origin.getRegionCode())) others.add(r);
        }
        others.sort(Comparator.<Region>comparingDouble(r -> r.distanceTo(origin))
                .thenComparing(Region::getRegionCode));

        List<Row> rows = new ArrayList<>();
        long cum = origin.getPopulation();
        rows.add(new Row(origin.getRegionCode(), 1, 1, cum));
        int stage = cum >= MoonRules.HALF_POPULATION ? 3 : 2;   // 다음에 더하는 동이 속할 단계
        if (cum >= MoonRules.GIBBOUS_POPULATION) return rows;   // 실제 데이터엔 없음(최대 동 약 11.5만)

        int rank = 1;
        for (Region r : others) {
            cum += r.getPopulation();
            rows.add(new Row(r.getRegionCode(), stage, ++rank, cum));
            if (stage == 2 && cum >= MoonRules.HALF_POPULATION) stage = 3;
            if (cum >= MoonRules.GIBBOUS_POPULATION) break;
        }
        return rows;
    }
}
