package com.boreumdal.model;

/** SGIS에서 받은 읍면동 한 곳. population 이 null 이면 인구 자료가 없는 곳. */
public record CollectedRegion(String regionCode, String sido, String sigungu, String dong,
                              double xCoor, double yCoor, Integer population) {
}
