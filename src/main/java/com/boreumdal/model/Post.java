package com.boreumdal.model;

import java.time.LocalDateTime;

import com.boreumdal.service.Thresholds;

public class Post {

    private long id;
    private long memberId;
    private String originRegionCode;
    private String content;
    private String originRegionName;  // 조회용: 작성 동 이름
    private int maxStage;             // 최고 도달 단계 (통계용 저장값)
    private int ownerSeenStage;       // 글쓴이가 보관함에서 마지막으로 확인한 최고 단계 (알림용)
    private boolean spreadBlocked;
    private boolean hidden;
    private int audience1;            // 작성 시점 잠재 응원자 수 (초승달·반달·차오르는 달 범위)
    private int audience2;
    private int audience3;
    private double entryHalf;         // 작성 시점에 정한 진입 점수
    private double entryGibbous;
    private double entryFull;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    // 조회 시 계산해서 채우는 값 (DB에 저장하지 않음)
    private double score;
    private Stage currentStage;
    private boolean expired;
    private int cheerCount;
    private int commentCount;          // 피드: 지우지 않은 댓글 수
    private boolean cheeredByMe;       // 피드: 보는 사람이 이미 응원했는지
    private String agoText;            // 피드: "3시간 전"처럼 쓴 지 얼마나 됐는지
    private LocalDateTime fallAt;      // 응원이 더 없으면 한 단계 내려가는 시각 (초승달이면 null)
    private LocalDateTime expireAt;    // 응원이 더 없으면 사라지는 시각
    private String fallIn;             // 화면용 "약 3시간"
    private String expireIn;
    private int myReachStage;          // 피드: 내 동이 처음 보이는 단계 (범위 밖 0)

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getMemberId() { return memberId; }
    public void setMemberId(long memberId) { this.memberId = memberId; }
    public String getOriginRegionCode() { return originRegionCode; }
    public void setOriginRegionCode(String originRegionCode) { this.originRegionCode = originRegionCode; }
    public String getOriginRegionName() { return originRegionName; }
    public void setOriginRegionName(String originRegionName) { this.originRegionName = originRegionName; }

    /** 화면용 작성 동 이름 (예: "개포1동"). 이름은 "시도 시군구 동" 이라 마지막 단어. 비어 있으면 "" */
    public String getOriginDong() {
        String[] w = words();
        return w.length == 0 ? "" : w[w.length - 1];
    }

    /** 화면용 작성 구 이름 (예: "강남구", 일반구면 "장안구"). 동 바로 앞 단어. 없으면 "" */
    public String getOriginGu() {
        String[] w = words();
        return w.length < 2 ? "" : w[w.length - 2];
    }

    private String[] words() {
        return originRegionName == null || originRegionName.isBlank() ? new String[0] : originRegionName.strip().split("\\s+");
    }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public int getMaxStage() { return maxStage; }
    public void setMaxStage(int maxStage) { this.maxStage = maxStage; }
    public int getOwnerSeenStage() { return ownerSeenStage; }
    public void setOwnerSeenStage(int ownerSeenStage) { this.ownerSeenStage = ownerSeenStage; }
    /** 보관함: 마지막으로 본 뒤 더 높이 차오름 */
    public boolean isNewlyRisen() { return maxStage > ownerSeenStage; }
    public Stage getMaxStageEnum() { return Stage.ofLevel(Math.max(1, maxStage)); }
    public boolean isSpreadBlocked() { return spreadBlocked; }
    public void setSpreadBlocked(boolean spreadBlocked) { this.spreadBlocked = spreadBlocked; }
    public boolean isHidden() { return hidden; }
    public void setHidden(boolean hidden) { this.hidden = hidden; }
    public int getAudience1() { return audience1; }
    public void setAudience1(int audience1) { this.audience1 = audience1; }
    public int getAudience2() { return audience2; }
    public void setAudience2(int audience2) { this.audience2 = audience2; }
    public int getAudience3() { return audience3; }
    public void setAudience3(int audience3) { this.audience3 = audience3; }
    public double getEntryHalf() { return entryHalf; }
    public void setEntryHalf(double entryHalf) { this.entryHalf = entryHalf; }
    public double getEntryGibbous() { return entryGibbous; }
    public void setEntryGibbous(double entryGibbous) { this.entryGibbous = entryGibbous; }
    public double getEntryFull() { return entryFull; }
    public void setEntryFull(double entryFull) { this.entryFull = entryFull; }
    /** 저장된 진입 점수로 계산용 묶음을 만든다 */
    public Thresholds getThresholds() { return new Thresholds(entryHalf, entryGibbous, entryFull); }

    /**
     * 이 글이 닿을 수 있는 가장 높은 단계(1~4).
     * 응원은 한 사람이 한 번, 1점이고 점수는 줄기만 하므로, 그 범위 이웃이 모두 한꺼번에 응원해도
     * 다음 단계 기준 점수에 못 미치면 거기서 더 오를 수 없다. (이웃 수는 글을 쓸 때 정해 둔 값)
     */
    public int getReachableStage() {
        if (audience1 < entryHalf) return 1;
        if (audience2 < entryGibbous) return 2;
        if (audience3 < entryFull) return 3;
        return 4;
    }

    /** 더 오르지 못하는 단계의 범위 안 이웃 수 (getReachableStage() == 4 이면 0) */
    public int getReachableAudience() {
        return switch (getReachableStage()) { case 1 -> audience1; case 2 -> audience2; case 3 -> audience3; default -> 0; };
    }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
    public LocalDateTime getFallAt() { return fallAt; }
    public void setFallAt(LocalDateTime fallAt) { this.fallAt = fallAt; }
    public LocalDateTime getExpireAt() { return expireAt; }
    public void setExpireAt(LocalDateTime expireAt) { this.expireAt = expireAt; }
    public String getFallIn() { return fallIn; }
    public void setFallIn(String fallIn) { this.fallIn = fallIn; }
    public String getExpireIn() { return expireIn; }
    public void setExpireIn(String expireIn) { this.expireIn = expireIn; }
    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
    public Stage getCurrentStage() { return currentStage; }
    public void setCurrentStage(Stage currentStage) { this.currentStage = currentStage; }
    public int getMyReachStage() { return myReachStage; }
    public void setMyReachStage(int myReachStage) { this.myReachStage = myReachStage; }
    public int getCommentCount() { return commentCount; }
    public void setCommentCount(int commentCount) { this.commentCount = commentCount; }
    public boolean isCheeredByMe() { return cheeredByMe; }
    public void setCheeredByMe(boolean cheeredByMe) { this.cheeredByMe = cheeredByMe; }
    public String getAgoText() { return agoText; }
    public void setAgoText(String agoText) { this.agoText = agoText; }
    public int getCheerCount() { return cheerCount; }
    public void setCheerCount(int cheerCount) { this.cheerCount = cheerCount; }
    public boolean isExpired() { return expired; }
    public void setExpired(boolean expired) { this.expired = expired; }
}
