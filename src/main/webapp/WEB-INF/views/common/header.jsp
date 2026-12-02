<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<%-- 숫자·날짜 표시를 한국 형식으로 (브라우저 언어 설정과 관계없이) --%>
<fmt:setLocale value="ko_KR" scope="request"/>
<!DOCTYPE html>
<html lang="ko">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>보름달</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.9/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.13.2/font/bootstrap-icons.min.css" rel="stylesheet">
    <link href="${pageContext.request.contextPath}/assets/css/style.css?v=${applicationScope.assetVer}" rel="stylesheet">
    <script src="${pageContext.request.contextPath}/assets/js/moon.js?v=${applicationScope.assetVer}"></script>
</head>
<body>
<%-- 지금 보고 있는 주소 (forward 된 경우 원래 요청 주소) : 왼쪽 메뉴에서 현재 위치를 강조하는 데 씀 --%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="curPath" value="${not empty requestScope['jakarta.servlet.forward.servlet_path'] ? requestScope['jakarta.servlet.forward.servlet_path'] : pageContext.request.servletPath}"/>
<nav class="navbar bg-body-tertiary shadow-sm sticky-top">
    <div class="container-fluid px-3 px-lg-4">
        <div class="d-flex align-items-center gap-2">
            <button class="btn btn-sm btn-outline-secondary d-lg-none" type="button"
                    data-bs-toggle="offcanvas" data-bs-target="#sideMenu" aria-controls="sideMenu" aria-label="메뉴 열기">
                <i class="bi bi-list"></i>
            </button>
            <a class="navbar-brand fw-bold" href="${ctx}/home">🌕 보름달</a>
        </div>
        <div class="d-flex align-items-center gap-2">
            <c:choose>
                <c:when test="${not empty sessionScope.loginUser}">
                    <span class="fw-semibold small"><c:out value="${sessionScope.loginUser.nickname}"/></span>
                    <form method="post" action="${ctx}/logout" class="d-inline">
                        <button type="submit" class="btn btn-outline-secondary btn-sm">로그아웃</button>
                    </form>
                </c:when>
                <c:otherwise>
                    <a class="btn btn-link btn-sm text-decoration-none" href="${ctx}/login">로그인</a>
                    <a class="btn btn-warning btn-sm" href="${ctx}/signup">회원가입</a>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</nav>
<div class="layout">
    <%-- 왼쪽 메뉴: 넓은 화면에서는 늘 보이고, 좁은 화면(휴대폰)에서는 ☰ 버튼으로 여닫는다 (Bootstrap offcanvas-lg) --%>
    <aside class="offcanvas-lg offcanvas-start side-menu" tabindex="-1" id="sideMenu" aria-labelledby="sideMenuLabel">
        <div class="offcanvas-header">
            <h5 class="offcanvas-title" id="sideMenuLabel">🌕 보름달</h5>
            <button type="button" class="btn-close btn-close-white" data-bs-dismiss="offcanvas" data-bs-target="#sideMenu" aria-label="닫기"></button>
        </div>
        <div class="offcanvas-body flex-column">
            <c:if test="${not empty sessionScope.loginUser}">
                <a class="side-region" href="${ctx}/me/region">
                    <i class="bi bi-geo-alt-fill"></i>
                    <c:choose>
                        <c:when test="${sessionScope.loginUser.hasRegion}"><c:out value="${sessionScope.loginUser.regionName}"/></c:when>
                        <c:otherwise>내 동네를 정해 주세요</c:otherwise>
                    </c:choose>
                </a>
                <a class="btn btn-warning w-100 fw-semibold mb-3" href="${ctx}/post/write">🌒 달 띄우기</a>
            </c:if>
            <nav class="nav flex-column side-nav">
                <div class="side-label">둘러보기</div>
                <a class="nav-link ${curPath == '/home' ? 'active' : ''}" href="${ctx}/home"><i class="bi bi-house"></i>홈</a>
                <a class="nav-link ${curPath == '/feed' ? 'active' : ''}" href="${ctx}/feed"><i class="bi bi-moon-stars"></i>동네 피드</a>
                <a class="nav-link ${curPath == '/map' ? 'active' : ''}" href="${ctx}/map"><i class="bi bi-map"></i>마음 지도</a>
                <a class="nav-link ${curPath == '/ranking' ? 'active' : ''}" href="${ctx}/ranking"><i class="bi bi-trophy"></i>이달의 달</a>
                <c:if test="${not empty sessionScope.loginUser}">
                    <div class="side-label">내 공간</div>
                    <a class="nav-link ${curPath == '/me/posts' ? 'active' : ''}" href="${ctx}/me/posts"><i class="bi bi-archive"></i>내 달 보관함
                        <c:if test="${requestScope.risenCount > 0}"><span class="badge rounded-pill text-bg-warning ms-auto" title="새로 차오른 내 달">🌙 ${requestScope.risenCount}</span></c:if>
                    </a>
                    <a class="nav-link ${curPath == '/me/criteria' ? 'active' : ''}" href="${ctx}/me/criteria"><i class="bi bi-stars"></i>달빛이 닿는 곳</a>
                    <a class="nav-link ${curPath == '/me/region' ? 'active' : ''}" href="${ctx}/me/region"><i class="bi bi-geo-alt"></i>내 동네 설정</a>
                </c:if>
                <%-- "상태 확인"(/status)은 개발·시연용이라 메뉴에서는 뺐다. 주소로 직접 들어가면 그대로 쓸 수 있다 --%>
            </nav>
        </div>
    </aside>
<main class="content">
