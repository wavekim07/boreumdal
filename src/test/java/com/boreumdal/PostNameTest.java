package com.boreumdal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.boreumdal.model.Post;

/** 피드·글 보기의 "○○동 이웃", "○○구" 표시용 이름 (12-02 전수검사: JSP에서 쪼개던 것을 Post로 옮김) */
class PostNameTest {

    private static Post named(String name) {
        Post p = new Post();
        p.setOriginRegionName(name);
        return p;
    }

    @Test
    void 시도_시군구_동() {
        Post p = named("서울특별시 강남구 개포1동");
        assertEquals("개포1동", p.getOriginDong());
        assertEquals("강남구", p.getOriginGu());
    }

    @Test
    void 일반구가_있으면_구_이름() {
        Post p = named("경기도 수원시 장안구 파장동");
        assertEquals("파장동", p.getOriginDong());
        assertEquals("장안구", p.getOriginGu());
    }

    @Test
    void 이름이_짧거나_없어도_오류_없음() {
        assertEquals("개포1동", named("개포1동").getOriginDong());
        assertEquals("", named("개포1동").getOriginGu());
        assertEquals("", named(null).getOriginDong());
        assertEquals("", named("  ").getOriginGu());
    }
}
