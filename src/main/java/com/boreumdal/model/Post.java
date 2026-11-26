package com.boreumdal.model;

import java.time.LocalDateTime;

public class Post {

    private long id;
    private long memberId;
    private String originRegionCode;
    private String content;
    private int maxStage;             // 최고 도달 단계 (통계용 저장값)
    private boolean spreadBlocked;
    private boolean hidden;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    // 조회 시 계산해서 채우는 값 (DB에 저장하지 않음)
    private double score;
    private Stage currentStage;
    private boolean expired;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getMemberId() { return memberId; }
    public void setMemberId(long memberId) { this.memberId = memberId; }
    public String getOriginRegionCode() { return originRegionCode; }
    public void setOriginRegionCode(String originRegionCode) { this.originRegionCode = originRegionCode; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public int getMaxStage() { return maxStage; }
    public void setMaxStage(int maxStage) { this.maxStage = maxStage; }
    public boolean isSpreadBlocked() { return spreadBlocked; }
    public void setSpreadBlocked(boolean spreadBlocked) { this.spreadBlocked = spreadBlocked; }
    public boolean isHidden() { return hidden; }
    public void setHidden(boolean hidden) { this.hidden = hidden; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
    public Stage getCurrentStage() { return currentStage; }
    public void setCurrentStage(Stage currentStage) { this.currentStage = currentStage; }
    public boolean isExpired() { return expired; }
    public void setExpired(boolean expired) { this.expired = expired; }
}
