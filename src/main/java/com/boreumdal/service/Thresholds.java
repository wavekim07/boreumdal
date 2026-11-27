package com.boreumdal.service;

/**
 * 글 하나의 단계 진입 점수 묶음. 글 작성 시점의 잠재 응원자 수로 한 번 계산해 posts에 저장(스냅샷)하고,
 * 이후 계산은 항상 저장된 값을 쓴다. 그래서 나중에 가입·이사가 생겨도 이 글의 기준은 바뀌지 않는다.
 *
 * @param half    초승달 → 반달 진입 점수 (초승달 범위 잠재 응원자 기준)
 * @param gibbous 반달 → 차오르는 달 진입 점수 (반달 범위 기준)
 * @param full    차오르는 달 → 보름달 진입 점수 (차오르는 달 범위 기준)
 */
public record Thresholds(double half, double gibbous, double full) {

    public Thresholds {
        if (!(half > 0 && half < gibbous && gibbous < full)) {
            throw new IllegalArgumentException("진입 점수는 0보다 크고 단계가 오를수록 커야 합니다");
        }
    }

    /**
     * 단계별 잠재 응원자 수(누적, 작성자 제외)로 진입 점수를 계산한다.
     * @param crescent 초승달 범위(작성 동) 회원 수
     * @param halfMoon 반달 범위 회원 수
     * @param gibbousMoon 차오르는 달 범위 회원 수
     */
    public static Thresholds fromAudience(int crescent, int halfMoon, int gibbousMoon) {
        int half = entryFor(crescent);
        // 단계가 오를 때마다 최소 인원만큼은 더 공감해야 한다. 이 규칙이 없으면 회원이 적은 곳에서
        // 세 단계 기준이 모두 3점이 되어 응원 3개로 한 번에 보름달(전국)이 된다 (2026-11-27 시험에서 발견).
        int gibbous = Math.max(half + MoonRules.MIN_CHEERERS, entryFor(halfMoon));
        int full = Math.max(gibbous + MoonRules.MIN_CHEERERS, entryFor(gibbousMoon));
        return new Thresholds(half, gibbous, full);
    }

    /** max(최소 인원, ⌈잠재 응원자 × 비율⌉) */
    public static int entryFor(int audience) {
        if (audience < 0) throw new IllegalArgumentException("잠재 응원자 수: " + audience);
        long need = ((long) audience * MoonRules.CHEER_PERCENT + 99) / 100;   // 정수 올림 나눗셈
        return (int) Math.max(MoonRules.MIN_CHEERERS, need);
    }

    /** 단계(level)에 들어가는 데 필요한 점수. 초승달은 0. */
    public double entry(int level) {
        return switch (level) {
            case 1 -> 0.0;
            case 2 -> half;
            case 3 -> gibbous;
            case 4 -> full;
            default -> throw new IllegalArgumentException("단계: " + level);
        };
    }
}
