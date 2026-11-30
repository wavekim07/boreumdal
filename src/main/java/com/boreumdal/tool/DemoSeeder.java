package com.boreumdal.tool;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;

import com.boreumdal.dao.MemberDAO;
import com.boreumdal.model.Member;
import com.boreumdal.service.CheerService;
import com.boreumdal.service.CommentService;
import com.boreumdal.service.PostService;
import com.boreumdal.util.DBUtil;

/**
 * 시연용 데모 데이터: 전국 여러 동에 데모 회원·글·응원을 넣는다.
 * Eclipse에서 이 파일 우클릭 > Run As > Java Application (웹 서버와 별개, DB만 사용).
 *
 * 규칙을 건너뛰지 않으려고 SQL로 직접 넣지 않고 실제 서비스(PostService.write, CheerService.cheer)를 그대로 부른다.
 * 그래서 퍼짐 범위·진입 점수·응원 자격이 실제 사용과 똑같이 계산된다.
 * 단, 응원 자격("글이 쓰이기 전에 동네를 정한 회원")을 맞추려고 데모 회원의 동네 정한 시각만 하루 전으로 둔다.
 * 다시 실행하면: 데모 회원은 그대로 쓰고(없는 사람만 만듦), 최근 24시간 안에 데모 글을 띄운 동네는 건너뛴다.
 * 그래서 달이 다 저문 뒤(며칠 지난 뒤) 다시 실행하면 새 달이 떠오른다. 비밀번호는 demo_members.sql 과 같은 demo1234.
 */
public class DemoSeeder {

    /** demo1234 의 jBCrypt 해시 (sql/demo_members.sql 과 같은 값) */
    private static final String HASH = "$2a$10$FYNPJben6orE3REjurH0aek/XM8W94Blo9hqs2uRVhWK29uogXpo2";

    /**
     * 동 코드, 그 동 글들의 응원 수(글마다 하나). 회원이 적을 때 진입 점수는 3/6/9점.
     * 응원이 몇 초에 걸쳐 들어가는 사이에도 점수가 아주 조금 줄어서(예: 9개 → 8.9997점) 기준에 딱 맞추면 못 넘는다.
     * 그래서 반달 4개, 차오르는 달 7개, 보름달 10개로 한 개씩 여유를 둔다 (2026-11-27 클라우드 시험에서 확인).
     */
    record Scenario(String regionCode, int[] cheers) {
    }

    static final List<Scenario> SCENARIOS = List.of(
        new Scenario("11090650", new int[] {10, 4, 0}),   // 서울 강북구 수유3동
        new Scenario("11090600", new int[] {4}),         // 번1동
        new Scenario("11090690", new int[] {7}),         // 삼양동
        new Scenario("11090700", new int[] {1}),         // 미아동
        new Scenario("11090740", new int[] {0}),         // 우이동
        new Scenario("21090730", new int[] {7, 1}),      // 부산 해운대구 우1동
        new Scenario("22010700", new int[] {4}),         // 대구 중구 동인동
        new Scenario("23040640", new int[] {1}),         // 인천 연수구 송도1동
        new Scenario("24010510", new int[] {0}),         // 광주 동구 충장동
        new Scenario("25030590", new int[] {4}),         // 대전 서구 둔산1동
        new Scenario("26020570", new int[] {0}),         // 울산 남구 삼산동
        new Scenario("29010514", new int[] {1}),         // 세종 도담동
        new Scenario("31014620", new int[] {4, 0}),      // 경기 수원시 영통구 광교1동
        new Scenario("32010630", new int[] {4}),         // 강원 춘천시 효자1동
        new Scenario("33043520", new int[] {0}),         // 충북 청주시 흥덕구 복대1동
        new Scenario("35011700", new int[] {1}),         // 전북 전주시 완산구 효자1동
        new Scenario("38112530", new int[] {7}),         // 경남 창원시 성산구 상남동
        new Scenario("39010660", new int[] {4})          // 제주 제주시 노형동
    );

    static final String[] CONTENTS = {
        "오늘 퇴근길에 본 노을이 너무 예뻐서 괜히 기분이 좋아졌어요. 다들 오늘 하루 수고 많으셨어요.",
        "이사 온 지 한 달인데 아직 아는 사람이 없어서 조금 외롭네요. 동네 산책 코스 추천해 주실 분?",
        "시험 끝났다! 결과는 모르겠지만 일단 오늘은 푹 잘래요.",
        "엘리베이터에서 처음 보는 이웃분이 먼저 인사해 주셔서 하루 종일 따뜻했어요.",
        "요즘 잠이 잘 안 와요. 다들 잠 안 올 때 뭐 하세요?",
        "첫 월급 받아서 부모님께 저녁 사 드렸어요. 별거 아닌데 뿌듯하네요.",
        "버스 정류장 앞 붕어빵 다시 시작했대요. 겨울이 왔나 봐요.",
        "면접 보고 왔는데 망한 것 같아요… 그래도 다음엔 더 잘할 수 있겠죠.",
        "길고양이한테 밥 주는 분 덕분에 우리 골목 고양이들이 통통해졌어요.",
        "오늘 처음으로 5km 쉬지 않고 뛰었어요!",
        "아이가 처음으로 혼자 신발을 신었어요. 별것 아닌데 눈물이 날 뻔했어요.",
        "비 오는 날 우산 씌워 주신 분, 고맙다는 말을 제대로 못 했어요. 감사합니다.",
        "자격증 합격했어요. 세 번째 도전이었어요.",
        "야근하는 날이 너무 많아서 지쳐요. 그래도 버텨 봅니다.",
        "동네 도서관 새로 생긴 열람실 진짜 좋아요. 조용하고 따뜻해요.",
        "오랜만에 친구랑 통화했는데 한 시간이 금방 갔어요.",
        "할머니 생신이라 다 같이 모였어요. 이런 날이 오래 갔으면.",
        "졸업 작품 드디어 제출! 이제 좀 자고 싶어요.",
        "새벽 시장 다녀왔는데 사람 사는 냄새가 나서 좋았어요.",
        "오늘 하루도 무사히 끝. 내일은 조금 더 웃을 수 있기를.",
        "처음 해 본 김장, 허리는 아픈데 너무 재밌었어요.",
        "공원에 단풍이 아직 남아 있어요. 이번 주말이 마지막일 듯해요.",
        "회사에서 칭찬받았어요. 오늘은 저한테 치킨 사 줄래요."
    };

    /** 응원을 4개 이상 받은 글에 이웃 1이 남기는 댓글 */
    static final String[] COMMENTS = {
        "저도 같은 마음이에요. 응원할게요!",
        "읽고 나니 저까지 기분이 좋아졌어요.",
        "고생 많으셨어요. 오늘은 푹 쉬세요.",
        "우리 동네에 이런 이야기가 떠서 좋아요."
    };

    public static void main(String[] args) throws Exception {
        MemberDAO memberDAO = new MemberDAO();
        PostService postService = new PostService();
        CheerService cheerService = new CheerService();
        CommentService commentService = new CommentService();
        // 날마다 다른 글로 시작하도록 (같은 문장이 매번 같은 동에 뜨지 않게)
        int contentIdx = java.time.LocalDate.now().getDayOfYear() * 7, posts = 0, cheers = 0, members = 0, comments = 0;

        for (Scenario s : SCENARIOS) {
            int need = 0;
            for (int c : s.cheers()) need = Math.max(need, c);
            long[] ids = new long[need + 1];                       // 0번 = 글쓴이, 1~ = 응원할 이웃
            List<Long> created = new java.util.ArrayList<>();
            for (int i = 0; i <= need; i++) {
                String userId = "s" + s.regionCode() + "_" + i;
                Member m = memberDAO.findByUserId(userId);
                if (m == null) {
                    ids[i] = memberDAO.insert(userId, HASH, "이웃" + s.regionCode().substring(5) + "-" + i);
                    memberDAO.updateRegion(ids[i], s.regionCode());
                    created.add(ids[i]);
                    members++;
                } else {
                    ids[i] = m.getId();
                }
            }
            if (!created.isEmpty()) backdateRegion(created);

            if (postedRecently(ids[0])) {
                System.out.println("최근 24시간 안에 띄운 달이 있어 건너뜀: " + s.regionCode());
                continue;
            }
            Member author = memberDAO.findById(ids[0]);
            for (int k : s.cheers()) {
                long postId = postService.write(author, CONTENTS[contentIdx++ % CONTENTS.length]);
                posts++;
                for (int i = 1; i <= k; i++) {
                    CheerService.Result r = cheerService.cheer(ids[i], postId);
                    if (!r.ok()) System.out.println("  응원 실패(규칙): " + r.message());
                    else cheers++;
                }
                if (k >= 4) {
                    commentService.write(memberDAO.findById(ids[1]), postId, COMMENTS[(int) (postId % COMMENTS.length)]);
                    comments++;
                }
                System.out.printf("%s 글 %d: 응원 %d개%n", author.getRegionName(), postId, k);
            }
        }
        System.out.printf("완료: 새 회원 %d명, 글 %d개, 응원 %d개, 댓글 %d개%n", members, posts, cheers, comments);
    }

    /** 글쓴이가 최근 24시간 안에 글을 썼는가 */
    private static boolean postedRecently(long memberId) throws Exception {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "SELECT 1 FROM posts WHERE member_id = ? AND created_at >= NOW() - INTERVAL 1 DAY LIMIT 1")) {
            ps.setLong(1, memberId);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** 응원 자격을 맞추려고 데모 회원의 '동네 정한 시각'만 하루 전으로 */
    private static void backdateRegion(List<Long> ids) throws Exception {
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(
                 "UPDATE members SET region_updated_at = NOW() - INTERVAL 1 DAY WHERE id = ?")) {
            for (long id : ids) {
                ps.setLong(1, id);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
