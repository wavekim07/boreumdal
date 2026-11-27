package com.boreumdal.map;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 행정구역 경계 도형. SGIS addr/stage.json(pg_yn=1)의 WKT(MULTIPOLYGON/POLYGON, UTM-K 미터)를 읽어
 * 점을 줄인 뒤(더글라스-포이커), 화면에 그릴 SVG 경로 글자로 바꾼다. DB·HTTP와 무관한 순수 계산.
 *
 * 왜 줄이나: 원본 경계는 점이 많아 전국을 그리면 페이지가 무거워진다.
 *           전국 지도는 수백 미터, 동네 지도는 수십 미터 오차면 눈으로 차이가 없다.
 */
public final class Shape {

    /** 고리 하나 = 닫힌 선. 점은 [x0, y0, x1, y1, ...] */
    public record Ring(double[] xy) {
        public int points() { return xy.length / 2; }
    }

    private static final Pattern RING = Pattern.compile("\\(([^()]+)\\)");

    private Shape() {
    }

    /** WKT 안의 가장 안쪽 괄호 하나하나가 고리(바깥 경계 또는 구멍)다. */
    public static List<Ring> parseWkt(String wkt) {
        List<Ring> rings = new ArrayList<>();
        if (wkt == null) return rings;
        Matcher m = RING.matcher(wkt);
        while (m.find()) {
            String[] pts = m.group(1).split(",");
            double[] xy = new double[pts.length * 2];
            int n = 0;
            for (String p : pts) {
                String[] v = p.trim().split("\\s+");
                if (v.length < 2) continue;
                xy[n++] = Double.parseDouble(v[0]);
                xy[n++] = Double.parseDouble(v[1]);
            }
            if (n >= 8) rings.add(new Ring(java.util.Arrays.copyOf(xy, n)));   // 점 4개 미만은 도형이 아님
        }
        return rings;
    }

    /** 신발끈 공식 넓이 (제곱미터, 부호 없음) */
    public static double area(Ring r) {
        double[] a = r.xy();
        double s = 0;
        for (int i = 0, n = a.length / 2; i < n; i++) {
            int j = (i + 1) % n;
            s += a[2 * i] * a[2 * j + 1] - a[2 * j] * a[2 * i + 1];
        }
        return Math.abs(s) / 2;
    }

    /**
     * 점 줄이기 + 작은 섬 빼기.
     * @param tolerance 이 거리(미터)보다 덜 휘는 점은 뺀다
     * @param minArea   이 넓이(제곱미터)보다 작은 고리는 뺀다. 단, 가장 큰 고리는 늘 남긴다.
     */
    public static List<Ring> simplify(List<Ring> rings, double tolerance, double minArea) {
        Ring largest = null;
        for (Ring r : rings) if (largest == null || area(r) > area(largest)) largest = r;
        List<Ring> out = new ArrayList<>();
        for (Ring r : rings) {
            if (r != largest && area(r) < minArea) continue;
            double[] s = douglasPeucker(r.xy(), tolerance);
            if (s.length >= 8) out.add(new Ring(s));
            else if (r == largest) out.add(r);    // 너무 줄어 사라지면 원본 유지
        }
        return out;
    }

    static double[] douglasPeucker(double[] xy, double tol) {
        int n = xy.length / 2;
        if (n < 4) return xy;
        boolean[] keep = new boolean[n];
        keep[0] = keep[n - 1] = true;
        java.util.ArrayDeque<int[]> stack = new java.util.ArrayDeque<>();
        stack.push(new int[] {0, n - 1});
        while (!stack.isEmpty()) {
            int[] seg = stack.pop();
            int a = seg[0], b = seg[1];
            double maxD = -1;
            int idx = -1;
            for (int i = a + 1; i < b; i++) {
                double d = distToSegment(xy, i, a, b);
                if (d > maxD) { maxD = d; idx = i; }
            }
            if (idx > 0 && maxD > tol) {
                keep[idx] = true;
                stack.push(new int[] {a, idx});
                stack.push(new int[] {idx, b});
            }
        }
        // 고리는 시작점 = 끝점이라 위 방식만으로는 한 점으로 줄 수 있다 → 시작점에서 가장 먼 점도 남김
        double far = -1;
        int farIdx = -1;
        for (int i = 1; i < n - 1; i++) {
            double dx = xy[2 * i] - xy[0], dy = xy[2 * i + 1] - xy[1];
            double d = dx * dx + dy * dy;
            if (d > far) { far = d; farIdx = i; }
        }
        if (farIdx > 0) keep[farIdx] = true;
        int cnt = 0;
        for (boolean k : keep) if (k) cnt++;
        double[] out = new double[cnt * 2];
        int j = 0;
        for (int i = 0; i < n; i++) {
            if (keep[i]) { out[j++] = xy[2 * i]; out[j++] = xy[2 * i + 1]; }
        }
        return out;
    }

    private static double distToSegment(double[] xy, int p, int a, int b) {
        double px = xy[2 * p], py = xy[2 * p + 1];
        double ax = xy[2 * a], ay = xy[2 * a + 1], bx = xy[2 * b], by = xy[2 * b + 1];
        double dx = bx - ax, dy = by - ay;
        double len2 = dx * dx + dy * dy;
        double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / len2));
        double qx = ax + t * dx - px, qy = ay + t * dy - py;
        return Math.sqrt(qx * qx + qy * qy);
    }

    /**
     * SVG 경로 글자. 좌표는 미터를 정수로 반올림(1m 차이는 안 보임).
     * SVG는 아래로 갈수록 y가 커지고 UTM-K는 북쪽으로 갈수록 커지므로 y에 -를 붙여 뒤집는다.
     * 구멍 고리도 같은 경로에 넣고 그릴 때 fill-rule="evenodd" 로 비운다.
     */
    public static String toSvgPath(List<Ring> rings) {
        StringBuilder sb = new StringBuilder();
        for (Ring r : rings) {
            double[] a = r.xy();
            int n = a.length / 2;
            if (n > 1 && a[0] == a[2 * n - 2] && a[1] == a[2 * n - 1]) n--;   // 마지막 점 = 첫 점이면 Z로 대신
            for (int i = 0; i < n; i++) {
                sb.append(i == 0 ? 'M' : 'L').append(Math.round(a[2 * i])).append(' ').append(-Math.round(a[2 * i + 1]));
            }
            sb.append('Z');
        }
        return sb.toString();
    }

    public static int pointCount(List<Ring> rings) {
        int c = 0;
        for (Ring r : rings) c += r.points();
        return c;
    }
}
