<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>

<h2 class="fw-bold">달 띄우기</h2>
<c:choose>
    <c:when test="${not sessionScope.loginUser.hasRegion}">
        <div class="alert alert-warning">글은 내 동네에서 처음 떠올라요. 먼저 <a href="${pageContext.request.contextPath}/me/region">내 동네를 설정</a>해 주세요.</div>
    </c:when>
    <c:otherwise>
        <p class="text-secondary">
            <strong><c:out value="${sessionScope.loginUser.regionName}"/></strong>에 🌒 초승달로 떠올라요.
            이웃의 응원을 받으면 가까운 동네부터 넓게 퍼지고, 응원이 끊기면 기울다가 사라져요. 이름은 보이지 않아요.
        </p>
        <c:if test="${not empty error}">
            <div class="alert alert-danger"><c:out value="${error}"/></div>
        </c:if>
        <form method="post" action="${pageContext.request.contextPath}/post/write" class="card border-0 shadow-sm">
            <div class="card-body">
                <textarea class="form-control border-0" name="content" id="content" rows="8" maxlength="${maxLength}"
                          placeholder="오늘 마음에 떠오른 이야기를 적어 주세요." required autofocus><c:out value="${content}"/></textarea>
            </div>
            <div class="card-footer bg-white d-flex justify-content-between align-items-center">
                <small class="text-secondary"><span id="count">0</span> / ${maxLength}자</small>
                <button type="submit" class="btn btn-warning fw-semibold">🌒 띄우기</button>
            </div>
        </form>
        <script>
            (function () {
                const t = document.getElementById('content'), n = document.getElementById('count');
                const update = () => { n.textContent = [...t.value].length; };
                t.addEventListener('input', update); update();
            })();
        </script>
    </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
