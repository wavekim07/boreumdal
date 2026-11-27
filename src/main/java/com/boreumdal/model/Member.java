package com.boreumdal.model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class Member implements Serializable {

    private long id;
    private String userId;
    private String passwordHash;
    private String nickname;
    private String regionCode;      // 내 동네 (SGIS 읍면동 코드 8자리)
    private String regionName;      // 화면 표시용 "서울특별시 강남구 역삼1동"
    private LocalDateTime regionUpdatedAt;  // 동네를 정하거나 바꾼 시각 (이 시각 이전에 쓰인 글에만 응원 가능)
    private LocalDateTime createdAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getRegionCode() { return regionCode; }
    public void setRegionCode(String regionCode) { this.regionCode = regionCode; }
    public String getRegionName() { return regionName; }
    public void setRegionName(String regionName) { this.regionName = regionName; }
    public boolean isHasRegion() { return regionCode != null; }
    public LocalDateTime getRegionUpdatedAt() { return regionUpdatedAt; }
    public void setRegionUpdatedAt(LocalDateTime regionUpdatedAt) { this.regionUpdatedAt = regionUpdatedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
