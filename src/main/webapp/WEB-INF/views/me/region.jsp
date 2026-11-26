<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>

<h2 class="fw-bold">내 동네 설정</h2>
<p class="text-secondary">내가 쓴 글은 이 동네에서 처음 떠올라요. 지금 설정:
    <strong>
        <c:choose>
            <c:when test="${sessionScope.loginUser.hasRegion}"><c:out value="${sessionScope.loginUser.regionName}"/></c:when>
            <c:otherwise>아직 없음</c:otherwise>
        </c:choose>
    </strong>
</p>

<c:if test="${not empty error}">
    <div class="alert alert-danger"><c:out value="${error}"/></div>
</c:if>

<form method="get" action="${pageContext.request.contextPath}/me/region" class="row g-2 mb-4">
    <div class="col-md-10">
        <input class="form-control" name="q" placeholder="동 이름으로 검색 (예: 역삼, 강남 역삼1동, 인제읍)"
               value="<c:out value='${q}'/>" autofocus>
    </div>
    <div class="col-md-2">
        <button class="btn btn-dark w-100" type="submit"><i class="bi bi-search"></i> 검색</button>
    </div>
</form>

<c:if test="${results != null}">
    <c:choose>
        <c:when test="${empty results}">
            <p class="text-secondary">검색 결과가 없어요. 동 이름을 다르게 입력해 보세요.</p>
        </c:when>
        <c:otherwise>
            <div class="list-group shadow-sm">
                <c:forEach var="r" items="${results}">
                    <form method="post" action="${pageContext.request.contextPath}/me/region" class="list-group-item d-flex justify-content-between align-items-center">
                        <div>
                            <div class="fw-semibold"><c:out value="${r.dong}"/></div>
                            <small class="text-secondary"><c:out value="${r.sido} ${r.sigungu}"/> · 주민 <fmt:formatNumber value="${r.population}"/>명</small>
                        </div>
                        <input type="hidden" name="regionCode" value="${r.regionCode}">
                        <button class="btn btn-outline-warning btn-sm" type="submit">이 동네로</button>
                    </form>
                </c:forEach>
            </div>
            <c:if test="${results.size() >= limit}">
                <p class="small text-secondary mt-2">결과가 많아 ${limit}개까지만 보여요. 시·군·구 이름을 같이 입력해 보세요.</p>
            </c:if>
        </c:otherwise>
    </c:choose>
</c:if>

<p class="small text-secondary mt-4">동네 목록과 인구: 통계청 SGIS 행정구역·주민등록 인구(2024).</p>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
