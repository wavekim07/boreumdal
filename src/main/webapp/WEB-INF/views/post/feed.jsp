<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<c:if test="${not empty param.notice}">
    <div class="alert alert-light border shadow-sm" role="status"><c:out value="${param.notice}"/></div>
</c:if>
<c:choose>
    <c:when test="${not sessionScope.loginUser.hasRegion}">
        <h2 class="fw-bold">동네 피드</h2>
        <div class="alert alert-warning">먼저 <a href="${ctx}/me/region">내 동네를 설정</a>해 주세요.</div>
    </c:when>
    <c:otherwise>
    <%-- SNS 피드처럼: 가운데 좁은 칸, 글마다 카드(머리: 달·동네·시간 / 본문 전체 / 아래: 응원·댓글) --%>
    <div class="feed-wrap">
        <div class="d-flex align-items-end justify-content-between mb-3">
            <div>
                <h2 class="fw-bold mb-0">동네 피드</h2>
                <div class="small text-secondary"><i class="bi bi-geo-alt"></i> <c:out value="${sessionScope.loginUser.regionName}"/> 하늘</div>
            </div>
            <div class="small text-secondary">지금 떠 있는 달 ${feed.total()}개</div>
        </div>

        <%-- 글쓰기 상자: 누르면 달 띄우기 화면으로 --%>
        <a class="feed-composer mb-3" href="${ctx}/post/write">
            <span class="moon moon-sm moon-crescent" aria-hidden="true"></span>
            <span class="feed-composer-input">오늘 어떤 마음이었나요?</span>
            <span class="btn btn-warning btn-sm fw-semibold">달 띄우기</span>
        </a>

        <%-- 단계 필터는 칩, 정렬·검색은 한 줄 (GET이라 주소로 공유·뒤로 가기 가능) --%>
        <div class="feed-chips mb-2" role="group" aria-label="단계 고르기">
            <c:forEach var="st" items="${['0', '1', '2', '3', '4']}">
                <c:url var="chipUrl" value="/feed"><c:param name="q" value="${q}"/><c:param name="sort" value="${sort}"/><c:param name="stage" value="${st}"/></c:url>
                <a class="feed-chip ${stage == st ? 'active' : ''}" href="${chipUrl}">${st == '0' ? '전체' : (st == '1' ? '🌒 초승달' : (st == '2' ? '🌓 반달' : (st == '3' ? '🌔 차오르는 달' : '🌕 보름달')))}</a>
            </c:forEach>
        </div>
        <form method="get" action="${ctx}/feed" class="feed-search mb-3">
            <input type="hidden" name="stage" value="${stage}">
            <div class="input-group input-group-sm">
                <span class="input-group-text bg-white border-end-0"><i class="bi bi-search"></i></span>
                <input class="form-control border-start-0" name="q" maxlength="50" placeholder="이야기 검색" value="<c:out value='${q}'/>">
                <select class="form-select flex-grow-0 w-auto" name="sort" onchange="this.form.submit()" aria-label="정렬">
                    <option value="latest" ${sort == 'latest' ? 'selected' : ''}>최신순</option>
                    <option value="score" ${sort == 'score' ? 'selected' : ''}>응원 많은 순</option>
                    <option value="fading" ${sort == 'fading' ? 'selected' : ''}>곧 사라질 순</option>
                </select>
            </div>
        </form>

        <c:choose>
            <c:when test="${feed.total() == 0}">
                <div class="feed-card text-center py-5">
                    <div class="moon moon-crescent mx-auto mb-3" aria-hidden="true"></div>
                    <p class="mb-3">${empty q and stage == 0 ? '아직 떠오른 달이 없어요.' : '조건에 맞는 달이 없어요.'}</p>
                    <a class="btn btn-warning" href="${ctx}/post/write">🌒 달 띄우기</a>
                </div>
            </c:when>
            <c:otherwise>
                <c:forEach var="p" items="${feed.items()}">
                    <c:set var="mine" value="${p.memberId == sessionScope.loginUser.id}"/>
                    <c:set var="nameParts" value="${p.originRegionName.split(' ')}"/>
                    <article class="feed-card" data-post-id="${p.id}">
                        <header class="feed-head">
                            <span class="moon moon-sm ${p.currentStage.cssClass}" data-feed-moon aria-hidden="true"></span>
                            <div class="flex-grow-1 overflow-hidden">
                                <div class="feed-who">${mine ? '나' : nameParts[nameParts.length - 1].concat(' 이웃')}</div>
                                <div class="feed-meta" title="<c:out value='${p.originRegionName}'/>"><c:out value="${nameParts[nameParts.length - 2]}"/> · ${p.agoText}</div>
                            </div>
                            <span class="feed-stage" data-feed-stage>${p.currentStage.emoji} ${p.currentStage.label}</span>
                        </header>
                        <a class="feed-body" href="${ctx}/post/view?id=${p.id}"><c:out value="${p.content}"/></a>
                        <footer class="feed-actions">
                            <c:choose>
                                <c:when test="${mine}">
                                    <span class="feed-act disabled" title="내 글에는 응원할 수 없어요">🌙 응원 <b>${p.cheerCount}</b></span>
                                </c:when>
                                <c:when test="${p.cheeredByMe}">
                                    <button type="button" class="feed-act done" disabled>🌙 응원했어요 <b>${p.cheerCount}</b></button>
                                </c:when>
                                <c:otherwise>
                                    <button type="button" class="feed-act" data-cheer-url="${ctx}/post/cheer">🌙 응원 <b>${p.cheerCount}</b></button>
                                </c:otherwise>
                            </c:choose>
                            <a class="feed-act" href="${ctx}/post/view?id=${p.id}#comments"><i class="bi bi-chat"></i> 댓글 <b>${p.commentCount}</b></a>
                            <span class="feed-left ms-auto">
                                <c:choose>
                                    <c:when test="${not empty p.fallIn}">${p.fallIn} 뒤 기울어요</c:when>
                                    <c:otherwise>${p.expireIn} 뒤 저물어요</c:otherwise>
                                </c:choose>
                            </span>
                        </footer>
                        <div class="feed-msg small" data-feed-msg role="status"></div>
                    </article>
                </c:forEach>

                <c:if test="${feed.totalPages() > 1}">
                    <c:url var="base" value="/feed"><c:param name="q" value="${q}"/><c:param name="sort" value="${sort}"/><c:param name="stage" value="${stage}"/></c:url>
                    <nav><ul class="pagination pagination-sm justify-content-center mt-3">
                        <c:forEach var="i" begin="1" end="${feed.totalPages()}">
                            <li class="page-item ${i == feed.page() ? 'active' : ''}"><a class="page-link" href="${base}&page=${i}">${i}</a></li>
                        </c:forEach>
                    </ul></nav>
                </c:if>
            </c:otherwise>
        </c:choose>
    </div>
    </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
