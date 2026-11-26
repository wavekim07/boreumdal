package com.boreumdal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.boreumdal.model.Stage;

/** 테스트 환경 확인용. 점수·단계 계산 테스트(T1~T12)는 계산 구현 때 추가한다. */
class StageTest {

    @Test
    void levelRoundTrip() {
        for (Stage s : Stage.values()) {
            assertEquals(s, Stage.ofLevel(s.getLevel()));
        }
    }
}
