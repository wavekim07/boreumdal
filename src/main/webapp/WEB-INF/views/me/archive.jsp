<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<div class="feed-wrap wide">

<h2 class="fw-bold mb-1">내 달 보관함</h2>
<p class="text-secondary">내가 띄운 달은 저문 뒤에도 여기 남아요 (최근 90일).</p>

<ul class="nav nav-pills mb-3">
    <li class="nav-item"><a class="nav-link ${tab == 'mine' ? 'active bg-dark' : 'text-dark'}" href="${ctx}/me/posts">내가 띄운 달</a></li>
    <li class="nav-item"><a class="nav-link ${tab == 'cheered' ? 'active bg-dark' : 'text-dark'}" href="${ctx}/me/posts?tab=cheered">내가 응원한 달</a></li>
</ul>

<c:if test="${not empty param.notice}">
    <div class="alert alert-light border shadow-sm" role="status"><c:out value="${param.notice}"/></div>
</c:if>
<c:if test="${risen > 0}">
    <div class="alert alert-warning border-0 shadow-sm" role="status">
        🌙 지난번에 본 뒤 <strong>${risen}개</strong>의 달이 더 높이 차올랐어요!
    </div>
</c:if>

<%-- 내 달의 여정: 최근 90일 내가 띄운 달이 각 단계까지 몇 개 갔는지 (ArchiveServlet) --%>
<c:if test="${tab == 'mine' and not empty posts}">
    <c:set var="stageNames" value="${['', '초승달', '반달', '차오르는 달', '보름달']}"/>
    <c:set var="stageCls" value="${['', 'moon-crescent', 'moon-half', 'moon-gibbous', 'moon-full']}"/>
    <div class="card border-0 shadow-sm mb-3"><div class="card-body">
        <h6 class="fw-bold mb-1">내 달의 여정</h6>
        <p class="small text-secondary mb-2">최근 90일 동안 띄운 달 ${posts.size()}개가 어디까지 차올랐는지예요.</p>
        <ul class="list-unstyled journey mb-0">
            <c:forEach var="k" begin="1" end="4">
                <li class="journey-row">
                    <span class="moon moon-sm ${stageCls[k]}" aria-hidden="true"></span>
                    <span class="journey-name">${stageNames[k]}${k > 1 ? '까지' : ''}</span>
                    <div class="journey-track"><div class="journey-bar" style="width: ${journeyPercent[k]}%"></div></div>
                    <span class="journey-num">${journey[k]}개 <small class="text-secondary">${journeyPercent[k]}%</small></span>
                </li>
            </c:forEach>
        </ul>
    </div></div>
</c:if>

<c:choose>
    <c:when test="${empty posts}">
        <div class="card border-0 shadow-sm"><div class="card-body text-center py-5">
            <p class="text-secondary mb-3">${tab == 'mine' ? '최근 90일 동안 띄운 달이 없어요.' : '아직 응원한 달이 없어요.'}</p>
            <a class="btn btn-warning" href="${ctx}/${tab == 'mine' ? 'post/write' : 'feed'}">${tab == 'mine' ? '🌒 달 띄우기' : '동네 피드 보기'}</a>
        </div></div>
    </c:when>
    <c:otherwise>
        <div class="list-group shadow-sm">
            <c:forEach var="p" items="${posts}">
                <a class="list-group-item list-group-item-action d-flex gap-3 align-items-start py-3 ${p.expired ? 'opacity-75' : ''}" href="${ctx}/post/view?id=${p.id}">
                    <div class="moon moon-sm ${p.expired ? '' : p.currentStage.cssClass} flex-shrink-0" aria-hidden="true"></div>
                    <div class="flex-grow-1 overflow-hidden">
                        <div class="line-clamp-2 mb-1"><c:out value="${p.content}"/></div>
                        <small class="text-secondary">
                            <c:choose>
                                <c:when test="${p.expired}">저문 달</c:when>
                                <c:otherwise>지금 ${p.currentStage.emoji} ${p.currentStage.label} · ${p.expireIn} 뒤 저물어요</c:otherwise>
                            </c:choose>
                            · 최고 ${p.maxStageEnum.emoji} ${p.maxStageEnum.label} · 응원 ${p.cheerCount} ·
                            ${p.createdAt.toLocalDate()}
                        </small>
                    </div>
                    <div class="d-flex flex-column align-items-end gap-1">
                        <c:if test="${tab == 'mine' and p.newlyRisen}"><span class="badge text-bg-warning">새로 차오름</span></c:if>
                        <c:if test="${p.hidden}"><span class="badge text-bg-danger">신고로 숨김</span></c:if>
                        <c:if test="${p.spreadBlocked and not p.hidden}"><span class="badge text-bg-secondary">신고로 퍼짐 멈춤</span></c:if>
                    </div>
                </a>
            </c:forEach>
        </div>
    </c:otherwise>
</c:choose>

</div>
<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
