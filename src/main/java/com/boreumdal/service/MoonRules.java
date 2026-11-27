package com.boreumdal.service;

/**
 * 보름달 규칙 숫자를 한곳에 모은 클래스.
 * [미정] 표시는 설계 문서에서 아직 확정되지 않은 값이며, 확정되면 여기만 고친다.
 */
public final class MoonRules {

    private MoonRules() {
    }

    /** 반달 범위 누적 인구 (시뮬레이션 확인값) */
    public static final int HALF_POPULATION = 200_000;
    /** 차오르는 달 범위 누적 인구 (시뮬레이션 확인값) */
    public static final int GIBBOUS_POPULATION = 2_000_000;

    /** 응원 점수 반감기(시간) (제안값으로 진행, 2026-11-26) */
    public static final double HALF_LIFE_HOURS = 12.0;

    /**
     * 응원 비율. 다음 단계 진입 점수 = max(MIN_CHEERERS, ⌈잠재 응원자 수 × CHEER_PERCENT ÷ 100⌉).
     * 뜻: "지금 이 글을 볼 수 있는 이웃 중 이 비율만큼 공감해야 다음 범위로 퍼진다".
     * 모든 단계에 같은 비율을 써서, 단계가 동네 크기가 아니라 공감한 비율로만 정해지게 한다.
     * 정수(%)로 두는 이유: 실수 곱셈은 비율에 따라 오차가 생긴다. 예: 7%면 100×0.07=7.000000000000001 → 올림하면 8.
     * 5%는 실제 활동률 데이터가 없어 판단으로 고른 값 (2026-11-27 파도김 결정, 시뮬레이션: 작업자료/1_기획).
     */
    public static final int CHEER_PERCENT = 5;

    /**
     * 최소 인원. 잠재 응원자가 적어 비율이 의미 없을 때의 하한.
     * 1명이면 한 사람이, 2명이면 아는 사람 둘이 맞춰 20만 명 범위로 퍼뜨릴 수 있어 3명 (2026-11-27 결정).
     */
    public static final int MIN_CHEERERS = 3;

    /**
     * 단계 최소 유지 시간(시간). 새 단계에 오른 글은 응원이 더 없어도 이 시간 동안은 그 범위에 보인다.
     * 2026-11-26 파도김 결정: 하락 완충 규칙 유지. 6시간은 2026-11-27 파도김 확정 (하루를 아침·점심·저녁·밤 4구간으로 나눈 한 구간: 새로 보이게 된 이웃이 하루 중 한 번은 볼 시간).
     */
    public static final double MIN_HOLD_HOURS = 6.0;

    /** 하락 기준 비율 = 0.5^(최소 유지 시간 ÷ 반감기). 6시간·12시간이면 약 0.707 */
    public static final double FALL_RATIO = Math.pow(0.5, MIN_HOLD_HOURS / HALF_LIFE_HOURS);

    /** 만료: 최소 보장 시간(시간)과 만료 점수 (제안값으로 진행, 2026-11-26) */
    public static final double MIN_LIFETIME_HOURS = 24.0;
    public static final double EXPIRE_SCORE = 0.5;

    /**
     * 신고 기준 (2026-11-27 파도김 결정).
     * 3건 → 확산 정지: 응원 최소 인원(3명)과 같은 기준. 세 사람이 같은 판단이면 한 사람의 장난이 아니다.
     *        초승달 범위에 묶이고 점수는 계속 줄어 자연히 저문다.
     * 5건 → 숨김: 글을 바로 안 보이게 하는 더 무거운 조치라 더 많은 사람의 동의가 필요하다.
     */
    public static final int REPORT_SPREAD_BLOCK = 3;
    public static final int REPORT_HIDE = 5;
}
