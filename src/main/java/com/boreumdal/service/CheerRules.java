package com.boreumdal.service;

import java.time.LocalDateTime;

import com.boreumdal.model.Post;
import com.boreumdal.model.Stage;

/**
 * 응원 자격 판단 (DB를 쓰지 않는 순수 계산). 글 보기 화면(버튼 표시)과 응원 저장(서버 재확인)이 같은 규칙을 쓴다.
 *
 * 원칙(설계 4.4): 응원할 수 있는 사람 = 글 작성 시점에 잠재 응원자로 센 회원 중 지금 이 글이 보이는 사람.
 * 그래서 비율(응원 ÷ 잠재 응원자)의 분자가 항상 분모 안에서만 나온다.
 */
public final class CheerRules {

    private CheerRules() {
    }

    /**
     * @param reachStage 응원하려는 회원의 동네가 이 글에서 처음 보이는 단계 (범위 밖이면 0)
     * @return 응원할 수 없으면 그 이유(화면 표시용), 할 수 있으면 null
     */
    public static String reason(Post p, Stage stage, boolean expired, long memberId,
                                String memberRegion, LocalDateTime regionUpdatedAt, int reachStage) {
        if (p.getDeletedAt() != null || p.isHidden()) return "응원할 수 없는 글이에요.";
        if (p.getMemberId() == memberId) return "내 글에는 응원할 수 없어요.";
        if (expired) return "이미 사라진 달이에요.";
        if (p.isSpreadBlocked()) return "신고로 퍼짐이 멈춘 글이에요.";
        if (memberRegion == null) return "내 동네를 먼저 설정해 주세요.";
        if (regionUpdatedAt == null || regionUpdatedAt.isAfter(p.getCreatedAt())) {
            return "이 글이 쓰인 뒤에 동네를 정해서, 이 글에는 응원할 수 없어요.";
        }
        if (reachStage < 1) {
            return stage == Stage.FULL
                    ? "보름달은 전국에 보이지만, 응원은 글이 쓰일 때 차오르는 달 범위 안에 있던 이웃만 할 수 있어요."
                    : "아직 내 동네까지 퍼지지 않은 글이에요.";
        }
        if (reachStage > stage.getLevel()) return "아직 내 동네까지 퍼지지 않은 글이에요.";
        return null;
    }
}
