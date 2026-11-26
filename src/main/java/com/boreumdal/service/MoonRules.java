package com.boreumdal.service;

/**
 * 보름달 규칙 숫자를 한곳에 모은 클래스.
 * [미정] 표시는 설계 문서에서 아직 확정되지 않은 값이며, 확정되면 여기만 고친다.
 */
public final class MoonRules {

    private MoonRules() {
    }

    /** 단계에 들어가는 데 필요한 점수. 초승달은 0. */
    public static double entryScore(int level) {
        return switch (level) {
            case 1 -> 0.0;
            case 2 -> HALF_ENTRY_SCORE;
            case 3 -> GIBBOUS_ENTRY_SCORE;
            case 4 -> FULL_ENTRY_SCORE;
            default -> throw new IllegalArgumentException("단계: " + level);
        };
    }

    /** 반달 범위 누적 인구 (시뮬레이션 확인값) */
    public static final int HALF_POPULATION = 200_000;
    /** 차오르는 달 범위 누적 인구 (시뮬레이션 확인값) */
    public static final int GIBBOUS_POPULATION = 2_000_000;

    /** 응원 점수 반감기(시간) (제안값으로 진행, 2026-11-26) */
    public static final double HALF_LIFE_HOURS = 12.0;

    /** [미정·임시값] 단계 진입 점수: 반달, 차오르는 달, 보름달 (응원 수 기준 테스트 후 확정) */
    public static final double HALF_ENTRY_SCORE = 5.0;
    public static final double GIBBOUS_ENTRY_SCORE = 15.0;
    public static final double FULL_ENTRY_SCORE = 40.0;

    /**
     * 단계 최소 유지 시간(시간). 새 단계에 오른 글은 응원이 더 없어도 이 시간 동안은 그 범위에 보인다.
     * 2026-11-26 파도김 결정: 하락 완충 규칙 유지. 시간은 Claude 추천값 6시간(하루 4구간 중 한 구간) — 확정 대기.
     */
    public static final double MIN_HOLD_HOURS = 6.0;

    /** 하락 기준 비율 = 0.5^(최소 유지 시간 ÷ 반감기). 6시간·12시간이면 약 0.707 */
    public static final double FALL_RATIO = Math.pow(0.5, MIN_HOLD_HOURS / HALF_LIFE_HOURS);

    /** 만료: 최소 보장 시간(시간)과 만료 점수 (제안값으로 진행, 2026-11-26) */
    public static final double MIN_LIFETIME_HOURS = 24.0;
    public static final double EXPIRE_SCORE = 0.5;
}
