<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>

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
                응원을 <fmt:formatNumber value="${post.entryHalf}"/>점만큼 받으면 🌓 반달이 되어 주변까지
                동네 <fmt:formatNumber value="${view.reach()[2][0]}"/>곳에 보여요.
            </div>
        </div>
    </div>
</c:if>

<div class="card border-0 shadow-sm mb-4">
    <div class="card-body">
        <div class="d-flex align-items-center gap-3 mb-3">
            <div id="moon" class="moon ${post.currentStage.cssClass}" aria-hidden="true"></div>
            <div>
                <div id="stageLabel" class="fs-5 fw-bold">${post.currentStage.emoji} ${post.currentStage.label}</div>
                <small class="text-secondary">
                    <c:out value="${post.originRegionName}"/>에서 떠오름 ·
                    ${post.createdAt.toString().replace('T', ' ')} ·
                    응원 <span id="cheerCount">${post.cheerCount}</span>
                    <span class="text-body-tertiary" title="응원 점수: 응원 하나가 1점, 12시간마다 절반으로 줄어요"> · 점수 <span id="score"><fmt:formatNumber value="${post.score}" maxFractionDigits="2"/></span></span>
                </small>
                <c:if test="${not post.expired}">
                    <div id="remain" class="small mt-1 text-body-secondary">
                        <i class="bi bi-hourglass-split"></i>
                        응원이 더 없으면
                        <span id="fallPart" class="${empty post.fallIn ? 'd-none' : ''}"><strong id="fallIn">${post.fallIn}</strong> 뒤 <span id="lowerLabel">${post.currentStage.lower.emoji} ${post.currentStage.lower.label}</span>로 기울고,</span>
                        <strong id="expireIn">${post.expireIn}</strong> 뒤 저물어요.
                    </div>
                </c:if>
                <c:if test="${view.author()}"><span class="badge text-bg-light ms-1">내 글</span></c:if>
                <c:if test="${post.expired}"><span class="badge text-bg-secondary ms-1">사라진 달</span></c:if>
            </div>
        </div>
        <p class="mb-3" style="white-space: pre-wrap;"><c:out value="${post.content}"/></p>
        <div class="d-flex align-items-center gap-3">
            <c:choose>
                <c:when test="${view.cheered()}">
                    <button class="btn btn-warning" disabled>🌙 응원했어요</button>
                </c:when>
                <c:when test="${empty view.cheerBlockedReason()}">
                    <button id="cheerBtn" class="btn btn-warning fw-semibold"
                            data-url="${pageContext.request.contextPath}/post/cheer" data-post-id="${post.id}">🌙 응원하기</button>
                </c:when>
                <c:otherwise>
                    <button class="btn btn-outline-secondary" disabled>🌙 응원하기</button>
                    <small class="text-secondary"><c:out value="${view.cheerBlockedReason()}"/></small>
                </c:otherwise>
            </c:choose>
            <small id="cheerMsg" class="text-secondary" role="status"></small>
            <c:if test="${not view.author() and not empty sessionScope.loginUser}">
                <c:choose>
                    <c:when test="${view.reported()}">
                        <span class="ms-auto small text-secondary"><i class="bi bi-flag-fill"></i> 신고했어요</span>
                    </c:when>
                    <c:otherwise>
                        <button class="btn btn-link btn-sm text-secondary ms-auto" type="button"
                                data-bs-toggle="collapse" data-bs-target="#reportForm" aria-expanded="false" aria-controls="reportForm">
                            <i class="bi bi-flag"></i> 신고
                        </button>
                    </c:otherwise>
                </c:choose>
            </c:if>
        </div>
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
    </div>
</div>

<%-- 댓글: 이름 대신 "글쓴이"·"이웃 N" (CommentService). 응원 점수에는 들어가지 않는다 --%>
<section id="comments" class="card border-0 shadow-sm mb-4">
    <div class="card-body">
        <h5 class="fw-bold mb-1">이웃의 한마디 <span class="text-secondary fs-6">${comments.stream().filter(x -> !x.deleted).count()}</span></h5>
        <p class="small text-secondary mb-3">이름 대신 글쓴이·이웃 번호로 보여요. 댓글은 달의 밝기(응원)에는 들어가지 않아요.</p>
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

<%-- 퍼지는 범위와 단계 기준: 글 작성 시점에 계산해 저장한 값 --%>
<h5 class="fw-bold">퍼지는 범위</h5>
<div class="table-responsive">
<table class="table table-sm bg-white shadow-sm align-middle">
    <thead class="table-light">
        <tr><th>단계</th><th class="text-end">보이는 동</th><th class="text-end">보이는 인구</th><th class="text-end">응원할 수 있는 이웃</th><th class="text-end">다음 단계까지 필요한 점수</th></tr>
    </thead>
    <tbody>
        <tr>
            <td>🌒 초승달</td>
            <td class="text-end"><fmt:formatNumber value="${view.reach()[1][0]}"/>곳</td>
            <td class="text-end"><fmt:formatNumber value="${view.reach()[1][1]}"/>명</td>
            <td class="text-end"><fmt:formatNumber value="${post.audience1}"/>명</td>
            <td class="text-end"><fmt:formatNumber value="${post.entryHalf}"/>점</td>
        </tr>
        <tr>
            <td>🌓 반달</td>
            <td class="text-end"><fmt:formatNumber value="${view.reach()[2][0]}"/>곳</td>
            <td class="text-end"><fmt:formatNumber value="${view.reach()[2][1]}"/>명</td>
            <td class="text-end"><fmt:formatNumber value="${post.audience2}"/>명</td>
            <td class="text-end"><fmt:formatNumber value="${post.entryGibbous}"/>점</td>
        </tr>
        <tr>
            <td>🌔 차오르는 달</td>
            <td class="text-end"><fmt:formatNumber value="${view.reach()[3][0]}"/>곳</td>
            <td class="text-end"><fmt:formatNumber value="${view.reach()[3][1]}"/>명</td>
            <td class="text-end"><fmt:formatNumber value="${post.audience3}"/>명</td>
            <td class="text-end"><fmt:formatNumber value="${post.entryFull}"/>점</td>
        </tr>
        <tr><td>🌕 보름달</td><td class="text-end">전국</td><td class="text-end">-</td><td class="text-end">-</td><td class="text-end">-</td></tr>
    </tbody>
</table>
</div>
<p class="small text-secondary">
    다음 단계 점수 = 지금 범위에서 응원할 수 있는 이웃 × 5% (최소 3점, 단계가 오를 때마다 최소 3점 더). 응원할 수 있는 이웃은 이 글이 쓰이기 전에 그 범위에 동네를 정해 둔 회원이에요(작성자 제외).
    응원 점수는 12시간마다 절반으로 줄어요.
</p>

<a class="btn btn-outline-secondary" href="${pageContext.request.contextPath}/feed">피드로</a>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
