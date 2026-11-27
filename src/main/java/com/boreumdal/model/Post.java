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
    public int getCheerCount() { return cheerCount; }
    public void setCheerCount(int cheerCount) { this.cheerCount = cheerCount; }
    public boolean isExpired() { return expired; }
    public void setExpired(boolean expired) { this.expired = expired; }
}
