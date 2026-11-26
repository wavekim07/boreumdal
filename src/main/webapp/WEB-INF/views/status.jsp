<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>

<h2 class="fw-bold">상태 확인</h2>
<c:choose>
    <c:when test="${dbOk}">
        <div class="alert alert-success">DB 연결 성공</div>
        <table class="table table-sm w-auto">
            <thead><tr><th>테이블</th><th class="text-end">행 수</th></tr></thead>
            <tbody>
            <c:forEach var="e" items="${counts}">
                <tr><td>${e.key}</td><td class="text-end">${e.value}</td></tr>
            </c:forEach>
            </tbody>
        </table>
    </c:when>
    <c:otherwise>
        <div class="alert alert-danger">DB 연결 실패: <c:out value="${dbError}"/></div>
        <p class="text-secondary">db.properties 값과 MySQL 실행 여부, sql/schema.sql 실행 여부를 확인해 주세요.</p>
    </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
