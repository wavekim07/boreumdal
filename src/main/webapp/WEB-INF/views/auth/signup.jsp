<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>

<div class="row justify-content-center">
    <div class="col-md-5">
        <div class="card border-0 shadow-sm">
            <div class="card-body p-4">
                <h2 class="h4 fw-bold mb-1 text-center">회원가입</h2>
                <p class="text-secondary small text-center mb-4">글은 익명으로 올라가요. 닉네임은 나에게만 보여요.</p>
                <c:if test="${not empty error}">
                    <div class="alert alert-danger"><c:out value="${error}"/></div>
                </c:if>
                <form method="post" action="${pageContext.request.contextPath}/signup">
                    <div class="mb-3">
                        <label class="form-label" for="userId">아이디</label>
                        <input class="form-control" id="userId" name="userId" required
                               pattern="[A-Za-z0-9_]{4,20}" value="<c:out value='${userId}'/>">
                        <div class="form-text">영문·숫자·밑줄 4~20자</div>
                    </div>
                    <div class="mb-3">
                        <label class="form-label" for="password">비밀번호</label>
                        <input class="form-control" id="password" name="password" type="password" required minlength="8" maxlength="64">
                        <div class="form-text">8자 이상</div>
                    </div>
                    <div class="mb-3">
                        <label class="form-label" for="passwordConfirm">비밀번호 확인</label>
                        <input class="form-control" id="passwordConfirm" name="passwordConfirm" type="password" required>
                    </div>
                    <div class="mb-4">
                        <label class="form-label" for="nickname">닉네임</label>
                        <input class="form-control" id="nickname" name="nickname" required minlength="2" maxlength="12"
                               value="<c:out value='${nickname}'/>">
                    </div>
                    <button class="btn btn-warning w-100" type="submit">가입하기</button>
                </form>
            </div>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
