package com.boreumdal.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.boreumdal.model.Stage;

/**
 * 응원 점수·현재 단계·만료 계산. DB를 읽거나 쓰지 않는 순수 계산 클래스.
 *
 * 현재 단계는 저장하지 않고, 응원 기록을 시간순으로 다시 따라가며(리플레이) 계산한다.
 * - 오르기: 응원을 받은 순간 점수가 다음 단계 진입 점수 이상이면 한 단계씩 오른다.
 * - 내리기: 응원 사이에는 점수가 줄기만 하므로, 다음 응원 직전(또는 지금) 점수가
 *           현재 단계 진입 점수 × FALL_RATIO 미만이면 한 단계씩 내린다.
 * 진입 점수는 글마다 다르며(Thresholds, 글 작성 시점 스냅샷) 호출하는 쪽이 넘겨준다.
 * 같은 응원 기록·같은 진입 점수·같은 시각이면 언제 계산해도 같은 결과가 나온다.
 */
public class MoonCalculator {

    /** 계산 결과 */
    public record Result(double score, Stage stage, Stage maxStage) {
    }

    /** 점수 = Σ 0.5^(경과시간 ÷ 반감기). now 이후의 응원은 세지 않는다. */
    public double score(List<LocalDateTime> cheerTimes, LocalDateTime now) {
        double sum = 0;
        for (LocalDateTime t : cheerTimes) {
            if (!t.isAfter(now)) sum += decay(hours(t, now));
        }
        return sum;
    }

    public Result evaluate(List<LocalDateTime> cheerTimes, LocalDateTime now, Thresholds th) {
        List<LocalDateTime> times = new ArrayList<>();
        for (LocalDateTime t : cheerTimes) {
            if (!t.isAfter(now)) times.add(t);
        }
        times.sort(null);

        int level = 1;
        int max = 1;
        double s = 0;                 // 직전 응원 시각 기준 점수
        LocalDateTime last = null;

        for (LocalDateTime t : times) {
            if (last != null) {
                s *= decay(hours(last, t));       // 이번 응원 직전까지 줄어든 점수
                level = fall(level, s, th);
            }
            s += 1;                                // 이번 응원
            last = t;
            while (level < 4 && s >= th.entry(level + 1)) {
                level++;
            }
            max = Math.max(max, level);
        }
        if (last != null) {
            s *= decay(hours(last, now));
            level = fall(level, s, th);
        }
        return new Result(s, Stage.ofLevel(level), Stage.ofLevel(max));
    }

    public Stage currentStage(List<LocalDateTime> cheerTimes, LocalDateTime now, Thresholds th) {
        return evaluate(cheerTimes, now, th).stage();
    }

    /** 만료 = 최소 보장 시간 경과 AND 초승달 AND 점수 < 만료 점수 */
    public boolean isExpired(LocalDateTime createdAt, List<LocalDateTime> cheerTimes, LocalDateTime now, Thresholds th) {
        if (hours(createdAt, now) < MoonRules.MIN_LIFETIME_HOURS) return false;
        Result r = evaluate(cheerTimes, now, th);
        return r.stage() == Stage.CRESCENT && r.score() < MoonRules.EXPIRE_SCORE;
    }

    /**
     * 앞으로 응원이 더 없을 때의 예상. 점수는 응원 사이에 0.5^(h/12)로만 줄어드므로 정확히 계산된다.
     * @param fallAt   지금 단계에서 한 단계 내려가는 시각 (초승달이면 null)
     * @param expireAt 사라지는 시각 = max(작성 + 최소 보장 시간, 점수가 만료 점수 아래로 내려가는 시각)
     */
    public record Forecast(LocalDateTime fallAt, LocalDateTime expireAt) {
    }

    public Forecast forecast(LocalDateTime createdAt, List<LocalDateTime> cheerTimes, LocalDateTime now, Thresholds th) {
        Result r = evaluate(cheerTimes, now, th);
        double s = r.score();
        LocalDateTime fallAt = null;
        int level = r.stage().getLevel();
        if (level > 1) {
            fallAt = after(now, hoursUntil(s, th.entry(level) * MoonRules.FALL_RATIO));
        }
        LocalDateTime minEnd = after(createdAt, MoonRules.MIN_LIFETIME_HOURS);
        LocalDateTime scoreEnd = after(now, hoursUntil(s, MoonRules.EXPIRE_SCORE));
        return new Forecast(fallAt, scoreEnd.isAfter(minEnd) ? scoreEnd : minEnd);
    }

    /** 점수 s가 limit 아래로 내려가기까지 걸리는 시간. s·0.5^(h/12) = limit → h = 12·log2(s/limit) */
    static double hoursUntil(double s, double limit) {
        if (s <= limit) return 0;
        return MoonRules.HALF_LIFE_HOURS * (Math.log(s / limit) / Math.log(2));
    }

    private static LocalDateTime after(LocalDateTime t, double hours) {
        return t.plusSeconds((long) Math.ceil(hours * 3600));
    }

    private static int fall(int level, double score, Thresholds th) {
        while (level > 1 && score < th.entry(level) * MoonRules.FALL_RATIO) {
            level--;
        }
        return level;
    }

    private static double decay(double hours) {
        return Math.pow(0.5, hours / MoonRules.HALF_LIFE_HOURS);
    }

    private static double hours(LocalDateTime from, LocalDateTime to) {
        return Duration.between(from, to).toMillis() / 3_600_000.0;
    }
}
