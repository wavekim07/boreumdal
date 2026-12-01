<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<div class="feed-wrap wide">

<h2 class="fw-bold mb-1">달빛이 닿는 곳</h2>
<p class="text-secondary">내 달이 차오를 때마다 어디까지 보이고, 어떻게 차오르는지 보여 줘요. 숫자는 글을 쓴 순간에 정해져요.</p>

<c:choose>
    <c:when test="${empty posts}">
        <div class="card border-0 shadow-sm"><div class="card-body text-center py-5">
            <p class="mb-3">최근 90일 동안 띄운 달이 없어요.</p>
            <a class="btn btn-warning" href="${ctx}/post/write">🌒 달 띄우기</a>
        </div></div>
    </c:when>
    <c:otherwise>
        <%-- 내 달 고르기: 펼침 목록(select)은 아래 카드 위에 겹쳐 보여서, 가로로 넘기는 카드 목록으로 --%>
        <div class="small text-secondary mb-1">어떤 달을 볼까요?</div>
        <nav class="moon-pick mb-3" aria-label="내 달 고르기">
            <c:forEach var="p" items="${posts}">
                <a class="moon-pick-item ${p.id == post.id ? 'active' : ''}" href="${ctx}/me/criteria?id=${p.id}"
                   ${p.id == post.id ? 'aria-current="true"' : ''}>
                    <span class="moon moon-sm ${p.expired ? '' : p.currentStage.cssClass}" aria-hidden="true"></span>
                    <span class="moon-pick-text">
                        <span class="moon-pick-meta">${p.createdAt.toString().substring(5, 16).replace('T', ' ')} · ${p.expired ? '저문 달' : p.currentStage.label}</span>
                        <span class="moon-pick-body"><c:out value="${p.content}"/></span>
                    </span>
                </a>
            </c:forEach>
        </nav>

        <div class="card border-0 shadow-sm mb-3">
            <div class="card-body d-flex gap-3 align-items-center">
                <div class="moon moon-sm ${post.expired ? '' : post.currentStage.cssClass}" aria-hidden="true"></div>
                <div class="overflow-hidden">
                    <div class="fw-semibold">${post.expired ? '저문 달' : post.currentStage.emoji.concat(' ').concat(post.currentStage.label)} · 응원 ${post.cheerCount} · 달빛 <fmt:formatNumber value="${post.score}" maxFractionDigits="2"/></div>
                    <div class="text-truncate small"><c:out value="${post.content}"/></div>
                </div>
                <a class="btn btn-sm btn-outline-dark ms-auto flex-shrink-0" href="${ctx}/post/view?id=${post.id}">글 보기</a>
            </div>
        </div>

<%-- 퍼지는 범위: 글 작성 시점에 계산해 저장한 값. 단계 기준(달빛)은 표에 숫자로 두지 않고 아래 문장으로만 (12-01 파도김: "얼마 더" 경쟁처럼 보이지 않게) --%>
<p class="small text-secondary mb-2">
    <strong>보이는 동·인구</strong>는 달빛이 퍼지는 범위(SGIS 주민등록 인구)이고,
    <strong>응원할 수 있는 이웃</strong>은 그 범위에서 이 글을 쓰기 전에 동네를 정해 둔 회원(글쓴이 제외)이에요.
</p>
<div class="table-responsive">
<table class="table table-sm bg-white shadow-sm align-middle">
    <thead class="table-light">
        <tr><th>단계</th><th class="text-end">보이는 동</th><th class="text-end">보이는 인구</th><th class="text-end">응원할 수 있는 이웃</th></tr>
    </thead>
    <tbody>
        <tr>
            <td>🌒 초승달</td>
            <td class="text-end"><fmt:formatNumber value="${view.reach()[1][0]}"/>곳</td>
            <td class="text-end"><fmt:formatNumber value="${view.reach()[1][1]}"/>명</td>
            <td class="text-end"><fmt:formatNumber value="${post.audience1}"/>명</td>
        </tr>
        <tr>
            <td>🌓 반달</td>
            <td class="text-end"><fmt:formatNumber value="${view.reach()[2][0]}"/>곳</td>
            <td class="text-end"><fmt:formatNumber value="${view.reach()[2][1]}"/>명</td>
            <td class="text-end"><fmt:formatNumber value="${post.audience2}"/>명</td>
        </tr>
        <tr>
            <td>🌔 차오르는 달</td>
            <td class="text-end"><fmt:formatNumber value="${view.reach()[3][0]}"/>곳</td>
            <td class="text-end"><fmt:formatNumber value="${view.reach()[3][1]}"/>명</td>
            <td class="text-end"><fmt:formatNumber value="${post.audience3}"/>명</td>
        </tr>
        <tr class="text-secondary"><td>🌕 보름달</td><td class="text-end">전국</td><td class="text-end">전국</td><td class="text-end">마지막 단계</td></tr>
    </tbody>
</table>
</div>
<p class="moon-steps-line mb-3">
    이웃의 응원이 모여 달빛이 <strong><fmt:formatNumber value="${post.entryHalf}"/></strong>이 되면 반달,
    <strong><fmt:formatNumber value="${post.entryGibbous}"/></strong>이 되면 차오르는 달,
    <strong><fmt:formatNumber value="${post.entryFull}"/></strong>이 되면 보름달이 돼요.
</p>
<c:if test="${post.reachableStage < 4}">
    <c:set var="stageNames" value="${['', '초승달', '반달', '차오르는 달', '보름달']}"/>
    <div class="reach-limit small mb-3">
        <i class="bi bi-info-circle"></i>
        이 글을 쓸 때 ${stageNames[post.reachableStage]} 범위에서 응원할 수 있는 이웃이 ${post.reachableAudience}명뿐이라, 모두 응원해도 다음 단계에 필요한 달빛에 닿지 않아요.
        그래서 이 달은 <strong>${stageNames[post.reachableStage]}까지가 최대</strong>예요. 응원 하나는 달빛 1이고, 이웃 수는 글을 쓴 순간에 정해져요.
    </div>
</c:if>
<p class="small text-secondary">
    단계마다 필요한 달빛 = 그 범위에서 응원할 수 있는 이웃 × 5% (최소 3, 단계가 오를 때마다 최소 3 더). 응원 하나가 달빛 1이에요.
    달빛은 12시간마다 절반으로 줄어요.
</p>

    </c:otherwise>
</c:choose>

</div>
<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
