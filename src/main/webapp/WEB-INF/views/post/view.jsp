<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>

<div class="card border-0 shadow-sm mb-4">
    <div class="card-body">
        <div class="d-flex align-items-center gap-3 mb-3">
            <div id="moon" class="moon ${post.currentStage.cssClass}" aria-hidden="true"></div>
            <div>
                <div id="stageLabel" class="fs-5 fw-bold">${post.currentStage.emoji} ${post.currentStage.label}</div>
                <small class="text-secondary">
                    <c:out value="${post.originRegionName}"/>에서 떠오름 ·
                    ${post.createdAt.toString().replace('T', ' ')} ·
                    응원 <span id="cheerCount">${post.cheerCount}</span> · 점수 <span id="score"><fmt:formatNumber value="${post.score}" maxFractionDigits="2"/></span>
                </small>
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
        </div>
    </div>
</div>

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
