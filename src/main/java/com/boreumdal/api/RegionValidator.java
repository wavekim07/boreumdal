package com.boreumdal.api;

/**
 * 수집한 읍면동 데이터 검증 규칙 (설계 문서 5장).
 * 실제 사례: 인천 남동구 구월2동(23050521) y=11939985 → 한 자리 많은 값이라 제외.
 */
public final class RegionValidator {

    public static final double X_MIN = 700_000, X_MAX = 1_400_000;
    public static final double Y_MIN = 1_400_000, Y_MAX = 2_100_000;

    private RegionValidator() {
    }

    /** 읍면동 코드는 SGIS 8자리 숫자 */
    public static boolean isDongCode(String cd) {
        return cd != null && cd.matches("\\d{8}");
    }

    /** UTM-K 좌표가 한국 범위 안인지 */
    public static boolean isValidCoord(double x, double y) {
        return !Double.isNaN(x) && !Double.isNaN(y)
                && x >= X_MIN && x <= X_MAX
                && y >= Y_MIN && y <= Y_MAX;
    }
}
