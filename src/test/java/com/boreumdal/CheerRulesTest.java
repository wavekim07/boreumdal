package com.boreumdal;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.boreumdal.model.Post;
import com.boreumdal.model.Stage;
import com.boreumdal.service.CheerRules;

/** 응원 자격: 작성 시점 잠재 응원자 중 지금 글이 보이는 사람만 */
class CheerRulesTest {

    private final LocalDateTime written = LocalDateTime.of(2026, 11, 27, 22, 0);
    private final LocalDateTime before = written.minusDays(1);

    private Post post() {
        Post p = new Post();
        p.setId(1);
        p.setMemberId(10);
        p.setCreatedAt(written);
        return p;
    }

    private String check(Post p, Stage stage, long member, LocalDateTime regionAt, int reach) {
        return CheerRules.reason(p, stage, false, member, "11230640", regionAt, reach);
    }

    @Test
    void 보이는_범위의_이웃은_응원_가능() {
        assertNull(check(post(), Stage.CRESCENT, 20, before, 1));
        assertNull(check(post(), Stage.HALF, 20, before, 2));
        assertNull(check(post(), Stage.FULL, 20, before, 3));
    }

    @Test
    void 작성자는_불가() {
        assertNotNull(check(post(), Stage.CRESCENT, 10, before, 1));
    }

    @Test
    void 글_작성_뒤에_동네를_정한_회원은_불가() {
        assertNotNull(check(post(), Stage.CRESCENT, 20, written.plusSeconds(1), 1));
        assertNotNull(check(post(), Stage.CRESCENT, 20, null, 1));
        assertNull(check(post(), Stage.CRESCENT, 20, written, 1));   // 같은 시각은 허용 (작성 시점 집계와 같은 기준 <=)
    }

    @Test
    void 아직_안_퍼진_동네나_범위_밖은_불가() {
        assertNotNull(check(post(), Stage.CRESCENT, 20, before, 2));
        assertNotNull(check(post(), Stage.HALF, 20, before, 0));
        assertNotNull(check(post(), Stage.FULL, 20, before, 0));     // 보름달은 보이지만 잠재 응원자가 아님
    }

    @Test
    void 만료_숨김_확산정지_글은_불가() {
        assertNotNull(CheerRules.reason(post(), Stage.CRESCENT, true, 20, "11230640", before, 1));
        Post hidden = post(); hidden.setHidden(true);
        assertNotNull(check(hidden, Stage.CRESCENT, 20, before, 1));
        Post blocked = post(); blocked.setSpreadBlocked(true);
        assertNotNull(check(blocked, Stage.CRESCENT, 20, before, 1));
    }
}
