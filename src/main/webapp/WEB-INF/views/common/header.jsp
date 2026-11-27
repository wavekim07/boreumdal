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
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.3/font/bootstrap-icons.min.css" rel="stylesheet">
    <link href="${pageContext.request.contextPath}/assets/css/style.css" rel="stylesheet">
</head>
<body>
<nav class="navbar navbar-expand-lg bg-body-tertiary shadow-sm">
    <div class="container">
        <a class="navbar-brand fw-bold" href="${pageContext.request.contextPath}/feed">🌕 보름달</a>
        <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#mainNav">
            <span class="navbar-toggler-icon"></span>
        </button>
        <div class="collapse navbar-collapse" id="mainNav">
            <ul class="navbar-nav ms-auto align-items-lg-center">
                <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/feed">동네 피드</a></li>
                <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/status">상태 확인</a></li>
                <c:choose>
                    <c:when test="${not empty sessionScope.loginUser}">
                        <li class="nav-item"><a class="nav-link fw-semibold" href="${pageContext.request.contextPath}/post/write">🌒 달 띄우기</a></li>
                        <li class="nav-item">
                            <a class="nav-link" href="${pageContext.request.contextPath}/me/region">
                                <i class="bi bi-geo-alt"></i>
                                <c:choose>
                                    <c:when test="${sessionScope.loginUser.hasRegion}"><c:out value="${sessionScope.loginUser.regionName}"/></c:when>
                                    <c:otherwise>내 동네 설정</c:otherwise>
                                </c:choose>
                            </a>
                        </li>
                        <li class="nav-item"><span class="nav-link fw-semibold"><c:out value="${sessionScope.loginUser.nickname}"/></span></li>
                        <li class="nav-item">
                            <form method="post" action="${pageContext.request.contextPath}/logout" class="d-inline">
                                <button type="submit" class="btn btn-outline-secondary btn-sm">로그아웃</button>
                            </form>
                        </li>
                    </c:when>
                    <c:otherwise>
                        <li class="nav-item"><a class="nav-link" href="${pageContext.request.contextPath}/login">로그인</a></li>
                        <li class="nav-item"><a class="btn btn-warning btn-sm" href="${pageContext.request.contextPath}/signup">회원가입</a></li>
                    </c:otherwise>
                </c:choose>
            </ul>
        </div>
    </div>
</nav>
<main class="container my-4">
