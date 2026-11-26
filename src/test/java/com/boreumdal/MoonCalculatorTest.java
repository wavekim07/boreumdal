package com.boreumdal;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.boreumdal.model.Stage;
import com.boreumdal.service.MoonCalculator;
import com.boreumdal.service.MoonRules;

/** 점수·단계·만료 규칙 검증. 진입 점수가 바뀌어도 통과하도록 MoonRules 값을 기준으로 쓴다. */
class MoonCalculatorTest {

    private final MoonCalculator calc = new MoonCalculator();
    private final LocalDateTime t0 = LocalDateTime.of(2026, 11, 26, 12, 0);

    private List<LocalDateTime> cheersAt(LocalDateTime t, int n) {
        return new ArrayList<>(Collections.nCopies(n, t));
    }

    private int halfEntry() {
        return (int) Math.ceil(MoonRules.HALF_ENTRY_SCORE);
    }

    @Test
    void 응원_없으면_초승달_점수0() {
        MoonCalculator.Result r = calc.evaluate(List.of(), t0);
        assertEquals(0.0, r.score());
        assertEquals(Stage.CRESCENT, r.stage());
    }

    @Test
    void 반감기마다_점수가_절반() {
        List<LocalDateTime> c = cheersAt(t0, 1);
        assertEquals(1.0, calc.score(c, t0), 1e-9);
        assertEquals(0.5, calc.score(c, t0.plusHours((long) MoonRules.HALF_LIFE_HOURS)), 1e-9);
    }

    @Test
    void 진입점수_도달하면_반달() {
        assertEquals(Stage.HALF, calc.currentStage(cheersAt(t0, halfEntry()), t0));
        assertEquals(Stage.CRESCENT, calc.currentStage(cheersAt(t0, halfEntry() - 1), t0));
    }

    @Test
    void 진입직후_최소유지시간_동안은_유지_지나면_하락() {
        // 진입 점수를 정확히 채운 글: 응원이 더 없으면 MIN_HOLD_HOURS 뒤에 내려가야 한다
        List<LocalDateTime> c = cheersAt(t0, halfEntry());
        long holdMin = (long) (MoonRules.MIN_HOLD_HOURS * 60);
        assertEquals(Stage.HALF, calc.currentStage(c, t0.plusMinutes(holdMin - 1)));
        assertEquals(Stage.CRESCENT, calc.currentStage(c, t0.plusMinutes(holdMin + 1)));
    }

    @Test
    void 하락후에는_진입점수를_다시_넘어야_재상승() {
        List<LocalDateTime> c = cheersAt(t0, halfEntry());
        LocalDateTime later = t0.plusHours(24);    // 점수가 1/4로 줄어 초승달
        c.add(later);                               // 응원 1개 추가: 아직 진입 점수 미만
        MoonCalculator.Result r = calc.evaluate(c, later);
        assertTrue(r.score() < MoonRules.HALF_ENTRY_SCORE);
        assertEquals(Stage.CRESCENT, r.stage());   // 하락선 위라도 진입선 미만이면 다시 오르지 않음
        assertEquals(Stage.HALF, r.maxStage());    // 최고 도달 기록은 남음
    }

    @Test
    void 여러_단계_한번에_하락() {
        int n = (int) Math.ceil(MoonRules.GIBBOUS_ENTRY_SCORE);
        List<LocalDateTime> c = cheersAt(t0, n);
        assertEquals(Stage.GIBBOUS, calc.currentStage(c, t0));
        assertEquals(Stage.CRESCENT, calc.currentStage(c, t0.plusDays(5)));
    }

    @Test
    void 미래_응원은_세지_않음() {
        assertEquals(0.0, calc.score(cheersAt(t0.plusHours(1), 3), t0));
    }

    @Test
    void 만료_조건() {
        // 응원 없는 글: 최소 보장 시간 전에는 만료 아님, 지나면 만료
        long life = (long) MoonRules.MIN_LIFETIME_HOURS;
        assertFalse(calc.isExpired(t0, List.of(), t0.plusHours(life - 1)));
        assertTrue(calc.isExpired(t0, List.of(), t0.plusHours(life)));
        // 응원이 남아 있으면(점수 >= 만료 점수) 만료 아님
        assertFalse(calc.isExpired(t0, cheersAt(t0.plusHours(life), 1), t0.plusHours(life)));
    }

    @Test
    void 하락비율은_유지시간과_반감기로_계산() {
        assertEquals(Math.pow(0.5, MoonRules.MIN_HOLD_HOURS / MoonRules.HALF_LIFE_HOURS), MoonRules.FALL_RATIO, 1e-12);
    }
}
