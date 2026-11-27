package com.boreumdal.model;

import java.time.LocalDateTime;

/** 댓글. 화면에는 닉네임 대신 "글쓴이" / "이웃 N" 같은 익명 이름(alias)만 보여 준다. */
public class Comment {
    private long id;
    private long postId;
    private long memberId;
    private String content;
    private boolean deleted;
    private LocalDateTime createdAt;
    // 화면용
    private String alias;
    private boolean byAuthor;   // 글쓴이가 단 댓글
    private boolean mine;       // 지금 보는 사람이 단 댓글

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getPostId() { return postId; }
    public void setPostId(long postId) { this.postId = postId; }
    public long getMemberId() { return memberId; }
    public void setMemberId(long memberId) { this.memberId = memberId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getAlias() { return alias; }
    public void setAlias(String alias) { this.alias = alias; }
    public boolean isByAuthor() { return byAuthor; }
    public void setByAuthor(boolean byAuthor) { this.byAuthor = byAuthor; }
    public boolean isMine() { return mine; }
    public void setMine(boolean mine) { this.mine = mine; }
    /** 화면용 "11-28 00:12" */
    public String getTimeText() {
        return createdAt == null ? "" : String.format("%02d-%02d %02d:%02d",
                createdAt.getMonthValue(), createdAt.getDayOfMonth(), createdAt.getHour(), createdAt.getMinute());
    }
}
