<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<div class="feed-wrap wide">
<a class="back-link" href="${pageContext.request.contextPath}/feed"><i class="bi bi-chevron-left"></i> 동네 피드</a>

<c:if test="${not empty param.notice}">
    <div class="alert alert-light border shadow-sm" role="status"><c:out value="${param.notice}"/></div>
</c:if>
<c:if test="${view.author() and (post.hidden or post.spreadBlocked)}">
    <div class="alert alert-secondary" role="status">
        ${post.hidden ? '신고가 5건 이상이라 이 글은 다른 사람에게 보이지 않아요.' : '신고가 3건 이상이라 이 글은 더 퍼지지 않고 내 동네에만 보여요.'}
    </div>
</c:if>
<c:if test="${param['new'] == '1' and view.author()}">
    <div class="alert alert-warning border-0 shadow-sm d-flex gap-3 align-items-center" role="status">
        <div class="fs-3">🌒</div>
        <div>
            <div class="fw-bold">달을 띄웠어요!</div>
            <div class="small">
                지금 <c:out value="${post.originRegionName}"/>에서
                이 글을 보고 응원할 수 있는 이웃은 <strong><fmt:formatNumber value="${post.audience1}"/>명</strong>이에요.
                응원이 모여 달빛이 <fmt:formatNumber value="${post.entryHalf}"/>이 되면 🌓 반달이 되어 주변까지
                동네 <fmt:formatNumber value="${view.reach()[2][0]}"/>곳에 보여요.
            </div>
        </div>
    </div>
</c:if>

<%-- 글 본문: 동네 피드 카드와 같은 모양(머리: 달·누가·언제 / 본문 / 행동 줄). id 는 app.js 가 응원 뒤 값을 바꿀 때 쓴다 --%>
<c:set var="nameParts" value="${post.originRegionName.split(' ')}"/>
<c:set var="liveComments" value="${comments.stream().filter(x -> !x.deleted).count()}"/>
<article class="feed-card post-main mb-3">
        <header class="feed-head">
            <div id="moon" class="moon ${post.currentStage.cssClass}" aria-hidden="true"></div>
            <div class="flex-grow-1 overflow-hidden">
                <div class="feed-who">${view.author() ? '나' : nameParts[nameParts.length - 1].concat(' 이웃')}
                    <c:if test="${post.expired}"><span class="badge text-bg-secondary ms-1">사라진 달</span></c:if></div>
                <div class="feed-meta"><c:out value="${post.originRegionName}"/>에서 떠오름 · ${post.createdAt.toString().substring(5, 16).replace('T', ' ')}</div>
            </div>
            <span id="stageLabel" class="feed-stage">${post.currentStage.emoji} ${post.currentStage.label}</span>
        </header>
        <div class="feed-body post-body"><c:out value="${post.content}"/></div>
        <c:if test="${not post.expired}">
            <div id="remain" class="small mb-2 text-body-secondary">
                <i class="bi bi-hourglass-split"></i>
                응원이 더 없으면
                <span id="fallPart" class="${empty post.fallIn ? 'd-none' : ''}"><strong id="fallIn">${post.fallIn}</strong> 뒤 <span id="lowerLabel">${post.currentStage.lower.emoji} ${post.currentStage.lower.label}</span>로 기울고,</span>
                <strong id="expireIn">${post.expireIn}</strong> 뒤 저물어요.
            </div>
        </c:if>
        <footer class="feed-actions">
            <c:choose>
                <c:when test="${view.cheered()}">
                    <button class="feed-act done" disabled>🌙 응원했어요</button>
                </c:when>
                <c:when test="${empty view.cheerBlockedReason()}">
                    <button id="cheerBtn" class="feed-act feed-act-main"
                            data-url="${pageContext.request.contextPath}/post/cheer" data-post-id="${post.id}">🌙 응원하기</button>
                </c:when>
                <c:otherwise>
                    <span class="feed-act disabled" title="<c:out value='${view.cheerBlockedReason()}'/>">🌙 응원하기</span>
                </c:otherwise>
            </c:choose>
            <span class="feed-act disabled">응원 <b id="cheerCount">${post.cheerCount}</b></span>
            <a class="feed-act" href="#comments"><i class="bi bi-chat"></i> 댓글 <b>${liveComments}</b></a>
            <span class="feed-left ms-auto" title="달빛: 응원 하나가 달빛 1, 12시간마다 절반으로 줄어요">달빛 <span id="score"><fmt:formatNumber value="${post.score}" maxFractionDigits="2"/></span></span>
            <c:if test="${view.author()}">
                <button class="feed-act" type="button" data-bs-toggle="collapse" data-bs-target="#deleteForm"
                        aria-expanded="false" aria-controls="deleteForm"><i class="bi bi-trash3"></i> 지우기</button>
            </c:if>
            <c:if test="${not view.author() and not empty sessionScope.loginUser}">
                <c:choose>
                    <c:when test="${view.reported()}">
                        <span class="feed-act disabled"><i class="bi bi-flag-fill"></i> 신고함</span>
                    </c:when>
                    <c:otherwise>
                        <button class="feed-act" type="button"
                                data-bs-toggle="collapse" data-bs-target="#reportForm" aria-expanded="false" aria-controls="reportForm">
                            <i class="bi bi-flag"></i> 신고
                        </button>
                    </c:otherwise>
                </c:choose>
            </c:if>
        </footer>
        <c:if test="${not empty view.cheerBlockedReason() and not view.cheered()}">
            <div class="feed-msg small text-secondary"><c:out value="${view.cheerBlockedReason()}"/></div>
        </c:if>
        <div id="cheerMsg" class="feed-msg small" role="status"></div>
        <c:if test="${view.author()}">
            <%-- 지우기 확인: 브라우저 확인창 대신 펼쳐지는 안내 --%>
            <form id="deleteForm" class="collapse delete-confirm" method="post" action="${pageContext.request.contextPath}/post/delete">
                <input type="hidden" name="postId" value="${post.id}">
                <div class="small mb-2">이 달을 지울까요? 지우면 피드·지도·보관함 어디에도 보이지 않고 되돌릴 수 없어요.</div>
                <div class="d-flex gap-2">
                    <button class="btn btn-sm btn-danger rounded-pill px-3" type="submit">지우기</button>
                    <button class="btn btn-sm btn-light rounded-pill px-3" type="button" data-bs-toggle="collapse" data-bs-target="#deleteForm">그만두기</button>
                </div>
            </form>
        </c:if>
        <c:if test="${not view.author() and not view.reported() and not empty sessionScope.loginUser}">
            <%-- 신고: 3건이면 더 퍼지지 않고, 5건이면 숨겨진다 (MoonRules) --%>
            <form id="reportForm" class="collapse mt-3 border-top pt-3" method="post" action="${pageContext.request.contextPath}/post/report">
                <input type="hidden" name="postId" value="${post.id}">
                <div class="small fw-semibold mb-2">어떤 점이 문제인가요?</div>
                <div class="d-flex flex-wrap gap-3 mb-2">
                    <c:forEach var="r" items="${reasons}" varStatus="s">
                        <div class="form-check">
                            <input class="form-check-input" type="radio" name="reason" id="reason${s.index}" value="${r.key}" required>
                            <label class="form-check-label small" for="reason${s.index}">${r.value}</label>
                        </div>
                    </c:forEach>
                </div>
                <div class="d-flex align-items-center gap-2">
                    <button class="btn btn-sm btn-outline-danger" type="submit">신고하기</button>
                    <small class="text-secondary">신고가 3건 모이면 더 퍼지지 않고, 5건이면 숨겨져요. 한 글에 한 번만 할 수 있어요.</small>
                </div>
            </form>
        </c:if>
</article>

<%-- 단계별로 어디까지 보이는지 간단히 (자세한 숫자는 글쓴이만 "달빛이 닿는 곳"에서) --%>
<c:set var="lv" value="${post.currentStage.level}"/>
<section class="card border-0 shadow-sm mb-4">
    <div class="card-body">
<h5 class="fw-bold mb-1">이 달이 보이는 곳</h5>
<p class="small text-secondary mb-3">응원이 모이면 오른쪽으로 차올라 더 넓게 보여요.</p>
<c:set var="rs" value="${post.reachableStage}"/>
<c:set var="lockNote" value="<span class='locked-note'><i class='bi bi-lock'></i> 이웃이 적어 닿기 어려워요</span>"/>
<ol class="stage-ladder list-unstyled mb-2">
    <li class="${lv == 1 ? 'now' : (lv > 1 ? 'past' : '')}"><div class="moon moon-sm moon-crescent"></div><div><strong>초승달</strong><span><c:out value="${post.originRegionName}"/></span></div></li>
    <li class="${lv == 2 ? 'now' : (lv > 2 ? 'past' : '')} ${rs < 2 ? 'locked' : ''}"><div class="moon moon-sm moon-half"></div><div><strong>반달</strong><span>주변 동네 <fmt:formatNumber value="${view.reach()[2][0]}"/>곳</span>${rs < 2 ? lockNote : ''}</div></li>
    <li class="${lv == 3 ? 'now' : (lv > 3 ? 'past' : '')} ${rs < 3 ? 'locked' : ''}"><div class="moon moon-sm moon-gibbous"></div><div><strong>차오르는 달</strong><span>동네 <fmt:formatNumber value="${view.reach()[3][0]}"/>곳</span>${rs < 3 ? lockNote : ''}</div></li>
    <li class="${lv == 4 ? 'now' : ''} ${rs < 4 ? 'locked' : ''}"><div class="moon moon-sm moon-full"></div><div><strong>보름달</strong><span>전국</span>${rs < 4 ? lockNote : ''}</div></li>
</ol>
<%-- 응원은 한 사람 한 번 달빛 1이라, 범위 안 이웃이 모두 응원해도 다음 기준에 못 미치면 더 오를 수 없다 (Post.getReachableStage) --%>
<c:if test="${rs < 4}">
    <c:set var="stageNames" value="${['', '초승달', '반달', '차오르는 달', '보름달']}"/>
    <p class="reach-limit small mb-0 mt-2">
        <i class="bi bi-info-circle"></i>
        이 글을 쓸 때 ${stageNames[rs]} 범위에서 응원할 수 있는 이웃이 ${post.reachableAudience}명뿐이라, 모두 응원해도 <strong>${stageNames[rs]}까지가 최대</strong>예요.
        <c:if test="${view.author()}">동네에 이웃이 더 모이면 다음에 띄우는 달은 더 멀리 갈 수 있어요.</c:if>
    </p>
</c:if>
<c:if test="${view.author()}"><p class="small mb-0 mt-2"><a href="${pageContext.request.contextPath}/me/criteria?id=${post.id}">내 달빛이 닿는 곳 자세히 보기 →</a></p></c:if>
    </div>
</section>

<%-- 댓글: 이름 대신 "글쓴이"·"이웃 N" (CommentService). 달빛(응원)에는 들어가지 않는다 --%>
<section id="comments" class="card border-0 shadow-sm mb-4">
    <div class="card-body">
        <h5 class="fw-bold mb-1">이웃의 한마디 <span class="text-secondary fs-6">${comments.stream().filter(x -> !x.deleted).count()}</span></h5>
        <p class="small text-secondary mb-3">이름 대신 글쓴이·이웃 번호로 보여요. 댓글은 달빛(응원)에는 들어가지 않아요.</p>
        <c:if test="${empty comments}">
            <p class="small text-body-tertiary">아직 댓글이 없어요. 따뜻한 한마디를 남겨 보세요.</p>
        </c:if>
        <ul class="list-unstyled comment-list mb-3">
            <c:forEach var="cm" items="${comments}">
                <li class="comment ${cm.byAuthor ? 'by-author' : ''} ${cm.mine ? 'mine' : ''}">
                    <div class="comment-head">
                        <span class="comment-alias">${cm.alias}</span>
                        <c:if test="${cm.mine}"><span class="badge text-bg-light">나</span></c:if>
                        <span class="text-body-tertiary">${cm.timeText}</span>
                        <c:if test="${cm.mine and not cm.deleted}">
                            <form class="ms-auto" method="post" action="${pageContext.request.contextPath}/post/comment/delete">
                                <input type="hidden" name="commentId" value="${cm.id}">
                                <button class="btn btn-link btn-sm p-0 text-secondary" type="submit">지우기</button>
                            </form>
                        </c:if>
                    </div>
                    <c:choose>
                        <c:when test="${cm.deleted}"><div class="comment-body text-body-tertiary fst-italic">지운 댓글이에요.</div></c:when>
                        <c:otherwise><div class="comment-body"><c:out value="${cm.content}"/></div></c:otherwise>
                    </c:choose>
                </li>
            </c:forEach>
        </ul>
        <c:choose>
            <c:when test="${empty commentBlocked}">
                <form method="post" action="${pageContext.request.contextPath}/post/comment" class="comment-form">
                    <input type="hidden" name="postId" value="${post.id}">
                    <label for="commentContent" class="visually-hidden">댓글</label>
                    <textarea id="commentContent" name="content" class="form-control" rows="2" maxlength="${commentMax}" required
                              placeholder="${view.author() ? '이웃에게 답해 보세요' : '따뜻한 한마디를 남겨 주세요'}"></textarea>
                    <div class="d-flex justify-content-between align-items-center mt-2">
                        <small class="text-secondary">${commentMax}자까지</small>
                        <button class="btn btn-sm btn-dark" type="submit">남기기</button>
                    </div>
                </form>
            </c:when>
            <c:otherwise><p class="small text-secondary mb-0"><c:out value="${commentBlocked}"/></p></c:otherwise>
        </c:choose>
    </div>
</section>


</div>
<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
