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
        <h2 class="fw-bold">동네 피드</h2>
        <p class="text-secondary"><c:out value="${sessionScope.loginUser.regionName}"/> 하늘에 지금 떠 있는 달이에요.</p>

        <%-- 검색·정렬·단계 필터 (GET이라 주소로 공유·뒤로 가기 가능) --%>
        <form method="get" action="${ctx}/feed" class="row g-2 mb-3">
            <div class="col-md-5">
                <input class="form-control" name="q" maxlength="50" placeholder="내용 검색" value="<c:out value='${q}'/>">
            </div>
            <div class="col-6 col-md-3">
                <select class="form-select" name="sort">
                    <option value="latest" ${sort == 'latest' ? 'selected' : ''}>최신순</option>
                    <option value="score" ${sort == 'score' ? 'selected' : ''}>응원 많은 순</option>
                    <option value="fading" ${sort == 'fading' ? 'selected' : ''}>곧 사라질 순</option>
                </select>
            </div>
            <div class="col-6 col-md-2">
                <select class="form-select" name="stage">
                    <option value="0">모든 달</option>
                    <option value="1" ${stage == 1 ? 'selected' : ''}>🌒 초승달</option>
                    <option value="2" ${stage == 2 ? 'selected' : ''}>🌓 반달</option>
                    <option value="3" ${stage == 3 ? 'selected' : ''}>🌔 차오르는 달</option>
                    <option value="4" ${stage == 4 ? 'selected' : ''}>🌕 보름달</option>
                </select>
            </div>
            <div class="col-md-2"><button class="btn btn-dark w-100" type="submit"><i class="bi bi-search"></i> 보기</button></div>
        </form>

        <c:choose>
            <c:when test="${feed.total() == 0}">
                <div class="card border-0 shadow-sm"><div class="card-body text-center py-5">
                    <div class="moon moon-crescent mx-auto mb-3" aria-hidden="true"></div>
                    <p class="mb-3">${empty q and stage == 0 ? '아직 떠오른 달이 없어요.' : '조건에 맞는 달이 없어요.'}</p>
                    <a class="btn btn-warning" href="${ctx}/post/write">🌒 달 띄우기</a>
                </div></div>
            </c:when>
            <c:otherwise>
                <p class="small text-secondary mb-2">${feed.total()}개</p>
                <div class="list-group shadow-sm mb-3">
                    <c:forEach var="p" items="${feed.items()}">
                        <a class="list-group-item list-group-item-action d-flex gap-3 align-items-start py-3" href="${ctx}/post/view?id=${p.id}">
                            <div class="moon moon-sm ${p.currentStage.cssClass} flex-shrink-0" aria-hidden="true"></div>
                            <div class="flex-grow-1 overflow-hidden">
                                <div class="text-truncate"><c:out value="${p.content}"/></div>
                                <small class="text-secondary">
                                    ${p.currentStage.emoji} ${p.currentStage.label} ·
                                    <c:out value="${p.originRegionName}"/> ·
                                    응원 ${p.cheerCount} ·
                                    <c:if test="${p.commentCount > 0}"><i class="bi bi-chat"></i> ${p.commentCount} ·</c:if>
                                    <c:choose>
                                        <c:when test="${not empty p.fallIn}">${p.fallIn} 뒤 기울어요</c:when>
                                        <c:otherwise>${p.expireIn} 뒤 저물어요</c:otherwise>
                                    </c:choose>
                                    <c:if test="${p.memberId == sessionScope.loginUser.id}"> · <span class="badge text-bg-light">내 글</span></c:if>
                                </small>
                            </div>
                        </a>
                    </c:forEach>
                </div>

                <c:if test="${feed.totalPages() > 1}">
                    <c:url var="base" value="/feed"><c:param name="q" value="${q}"/><c:param name="sort" value="${sort}"/><c:param name="stage" value="${stage}"/></c:url>
                    <nav><ul class="pagination justify-content-center">
                        <c:forEach var="i" begin="1" end="${feed.totalPages()}">
                            <li class="page-item ${i == feed.page() ? 'active' : ''}"><a class="page-link" href="${base}&page=${i}">${i}</a></li>
                        </c:forEach>
                    </ul></nav>
                </c:if>
            </c:otherwise>
        </c:choose>
    </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
