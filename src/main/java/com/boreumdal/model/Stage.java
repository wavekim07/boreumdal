package com.boreumdal.model;

/** 글의 퍼짐 단계. level 값은 DB(post_reach.reach_stage, posts.max_stage)에 저장되는 숫자. */
public enum Stage {
    CRESCENT(1, "🌒", "초승달"),     // 작성 동만
    HALF(2, "🌓", "반달"),           // 누적 인구 20만 명 범위
    GIBBOUS(3, "🌔", "차오르는 달"), // 누적 인구 200만 명 범위
    FULL(4, "🌕", "보름달");         // 전국

    private final int level;
    private final String emoji;
    private final String label;

    Stage(int level, String emoji, String label) {
        this.level = level;
        this.emoji = emoji;
        this.label = label;
    }

    public int getLevel() { return level; }
    public String getEmoji() { return emoji; }
    public String getLabel() { return label; }
    /** 화면의 달 모양 CSS 클래스 (style.css의 .moon-*) */
    public String getCssClass() {
        return switch (this) {
            case CRESCENT -> "moon-crescent";
            case HALF -> "moon-half";
            case GIBBOUS -> "moon-gibbous";
            case FULL -> "moon-full";
        };
    }

    /** 한 단계 아래 (초승달이면 초승달) */
    public Stage getLower() {
        return level == 1 ? this : ofLevel(level - 1);
    }

    public static Stage ofLevel(int level) {
        for (Stage s : values()) {
            if (s.level == level) return s;
        }
        throw new IllegalArgumentException("알 수 없는 단계: " + level);
    }
}
