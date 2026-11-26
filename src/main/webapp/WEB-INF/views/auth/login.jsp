<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>

<div class="row justify-content-center">
    <div class="col-md-5">
        <div class="card border-0 shadow-sm">
            <div class="card-body p-4">
                <h2 class="h4 fw-bold mb-4 text-center">🌒 로그인</h2>
                <c:if test="${param.joined == '1'}">
                    <div class="alert alert-success">가입이 완료됐어요. 로그인해 주세요.</div>
                </c:if>
                <c:if test="${not empty error}">
                    <div class="alert alert-danger"><c:out value="${error}"/></div>
                </c:if>
                <form method="post" action="${pageContext.request.contextPath}/login">
                    <div class="mb-3">
                        <label class="form-label" for="userId">아이디</label>
                        <input class="form-control" id="userId" name="userId" required value="<c:out value='${userId}'/>">
                    </div>
                    <div class="mb-4">
                        <label class="form-label" for="password">비밀번호</label>
                        <input class="form-control" id="password" name="password" type="password" required>
                    </div>
                    <button class="btn btn-dark w-100" type="submit">로그인</button>
                </form>
                <p class="text-center small mt-3 mb-0">처음이신가요? <a href="${pageContext.request.contextPath}/signup">회원가입</a></p>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
