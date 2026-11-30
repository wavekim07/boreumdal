<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<div class="feed-wrap wide">
<c:set var="week" value="${stats.period() == 'WEEK'}"/>

<div class="d-flex flex-wrap align-items-end justify-content-between gap-2 mb-3">
    <div>
        <h2 class="fw-bold mb-1">${week ? '이번 주의 달' : '이번 달의 달'}</h2>
        <p class="text-secondary mb-0">
            ${stats.from().toLocalDate()} 부터 지금까지 떠오른 달 중에서 가장 높이 차오른 달이에요.
        </p>
    </div>
    <div class="btn-group" role="group" aria-label="기간">
        <a class="btn btn-sm ${week ? 'btn-dark' : 'btn-outline-dark'}" href="${ctx}/ranking?period=week">이번 주</a>
        <a class="btn btn-sm ${week ? 'btn-outline-dark' : 'btn-dark'}" href="${ctx}/ranking?period=month">이번 달</a>
    </div>
</div>

<%-- 숫자 카드 대신 한 문장으로: 이 기간에 이웃들이 함께한 마음 (StatsService.Together) --%>
<p class="together-line mb-4">
    <i class="bi bi-moon-stars"></i>
    <c:choose>
        <c:when test="${stats.posts() == 0}">${week ? '이번 주' : '이번 달'}에는 아직 떠오른 달이 없어요. 첫 달을 띄워 보세요.</c:when>
        <c:otherwise>
            ${week ? '이번 주' : '이번 달'} 달 <strong><fmt:formatNumber value="${stats.posts()}"/>개</strong>가 떠올라
            <strong>${stats.fullCount()}개</strong>가 보름달까지 차올랐어요.
            이웃 <strong>${stats.together().cheerers()}명</strong>이 달 <strong>${stats.together().cheeredPosts()}개</strong>에 응원을 보냈고,
            댓글 <strong>${stats.together().comments()}개</strong>가 오갔어요.
        </c:otherwise>
    </c:choose>
</p>

<h5 class="fw-bold">가장 높이 차오른 달</h5>
<c:choose>
    <c:when test="${empty stats.top()}">
        <div class="card border-0 shadow-sm mb-4"><div class="card-body text-center py-5 text-secondary">아직 이 기간에 떠오른 달이 없어요.</div></div>
    </c:when>
    <c:otherwise>
        <ol class="list-group list-group-numbered shadow-sm mb-2 rank-list">
            <c:forEach var="r" items="${stats.top()}">
                <li class="list-group-item d-flex gap-3 align-items-center py-3 ${r.rank() <= 3 ? 'rank-top' : ''}">
                    <div class="moon moon-sm ${r.post().maxStageEnum.cssClass} flex-shrink-0" aria-hidden="true"></div>
                    <div class="flex-grow-1 overflow-hidden">
                        <c:choose>
                            <c:when test="${r.canView()}">
                                <a class="text-truncate d-block text-body text-decoration-none" href="${ctx}/post/view?id=${r.post().id}"><c:out value="${r.post().content}"/></a>
                            </c:when>
                            <c:otherwise>
                                <span class="text-truncate d-block text-secondary"><i class="bi bi-lock"></i> 아직 우리 동네까지 오지 않은 달이에요</span>
                            </c:otherwise>
                        </c:choose>
                        <small class="text-secondary">
                            최고 ${r.post().maxStageEnum.emoji} ${r.post().maxStageEnum.label} ·
                            응원 ${r.post().cheerCount} · <c:out value="${r.area()}"/>
                            <c:if test="${r.post().expired}"> · 저문 달</c:if>
                        </small>
                    </div>
                </li>
            </c:forEach>
        </ol>
        <p class="small text-secondary mb-4">순위는 최고로 차오른 단계, 받은 응원 수, 먼저 떠오른 순서로 정해요. 순위에는 동 이름 대신 시·군·구까지만 보여요.</p>
    </c:otherwise>
</c:choose>


</div>
<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
