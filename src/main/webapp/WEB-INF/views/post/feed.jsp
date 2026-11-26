<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>

<h2 class="fw-bold">동네 피드</h2>
<c:choose>
    <c:when test="${empty sessionScope.loginUser}">
        <p class="text-secondary">로그인하면 내 동네에 떠오른 달을 볼 수 있어요.</p>
    </c:when>
    <c:when test="${not sessionScope.loginUser.hasRegion}">
        <div class="alert alert-warning">먼저 <a href="${pageContext.request.contextPath}/me/region">내 동네를 설정</a>해 주세요.</div>
    </c:when>
    <c:otherwise>
        <p class="text-secondary"><c:out value="${sessionScope.loginUser.regionName}"/> 하늘이에요. 글 목록은 다음 단계에서 붙입니다.</p>
    </c:otherwise>
</c:choose>

<div class="card border-0 shadow-sm">
    <div class="card-body text-center py-5">
        <div class="moon moon-crescent mx-auto mb-3" aria-hidden="true"></div>
        <p class="mb-0">아직 떠오른 달이 없어요.</p>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
