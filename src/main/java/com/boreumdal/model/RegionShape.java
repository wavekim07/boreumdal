package com.boreumdal.model;

/**
 * 지도에 그릴 행정구역 경계 한 개.
 * level 1 = 시도(2자리), 2 = 시군구·일반구(5자리), 3 = 읍면동(8자리).
 * svgPath 는 UTM-K 미터 좌표(y는 뒤집음)로 된 SVG 경로 글자.
 */
public record RegionShape(String code, int level, String parentCode, String name,
                          double centerX, double centerY, int pointCount, String svgPath) {
}
