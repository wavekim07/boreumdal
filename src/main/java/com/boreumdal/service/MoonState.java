package com.boreumdal.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import com.boreumdal.model.Post;
import com.boreumdal.model.Stage;

/**
 * 글 하나에 "지금 상태"를 채운다: 점수, 현재 단계, 만료, 응원 수, 남은 시간.
 * 피드·글 보기·보관함·마음 지도·이달의 달이 모두 이 한 곳을 써서 계산 결과가 화면마다 달라지지 않게 한다.
 */
public final class MoonState {

    private static final MoonCalculator CALC = new MoonCalculator();

    private MoonState() {
    }

    public static void apply(Post p, List<LocalDateTime> cheerTimes, LocalDateTime now) {
        Thresholds th = p.getThresholds();
        MoonCalculator.Result r = CALC.evaluate(cheerTimes, now, th);
        Stage stage = p.isSpreadBlocked() ? Stage.CRESCENT : r.stage();   // 확산 정지 글은 초승달 범위 고정
        p.setScore(r.score());
        p.setCurrentStage(stage);
        p.setCheerCount(cheerTimes.size());
        p.setExpired(CALC.isExpired(p.getCreatedAt(), cheerTimes, now, th));
        MoonCalculator.Forecast f = CALC.forecast(p.getCreatedAt(), cheerTimes, now, th);
        p.setFallAt(stage == Stage.CRESCENT ? null : f.fallAt());
        p.setExpireAt(f.expireAt());
        p.setFallIn(p.getFallAt() == null ? null : remain(now, p.getFallAt()));
        p.setExpireIn(remain(now, f.expireAt()));
    }

    /** 남은 시간 글자: "곧", "약 40분", "약 2시간 30분", "약 9시간", "약 1일 3시간" */
    public static String remain(LocalDateTime now, LocalDateTime at) {
        long min = Duration.between(now, at).toMinutes();
        if (min < 1) return "곧";
        if (min < 60) return "약 " + min + "분";
        long h = min / 60, m = min % 60;
        if (h < 3) return m == 0 ? "약 " + h + "시간" : "약 " + h + "시간 " + m + "분";
        if (h < 24) return "약 " + h + "시간";
        return h % 24 == 0 ? "약 " + (h / 24) + "일" : "약 " + (h / 24) + "일 " + (h % 24) + "시간";
    }
}
