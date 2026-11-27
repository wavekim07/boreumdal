<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<c:choose>
    <c:when test="${empty sessionScope.loginUser}">
        <%-- 처음 온 사람용 안내: 규칙을 3줄로, 달 4단계를 그림으로 --%>
        <section class="intro mb-4">
            <div class="intro-moon moon moon-full" aria-hidden="true"></div>
            <h1 class="fw-bold">마음이 모이면,<br>달이 차올라요</h1>
            <p class="intro-lead">보름달은 이름 없이 마음을 띄우는 동네 하늘이에요.</p>
            <ol class="intro-steps">
                <li><strong>달을 띄워요.</strong> 글은 내 동네에만 초승달로 떠올라요.</li>
                <li><strong>이웃이 응원해요.</strong> 응원이 모이면 달이 차오르고, 가까운 동네부터 차례로 퍼져요.</li>
                <li><strong>응원이 끊기면 저물어요.</strong> 응원 점수는 12시간마다 절반이 돼요. 그래서 지금 마음이 모이는 이야기만 하늘에 남아요.</li>
            </ol>
            <div class="intro-phases" aria-label="달 4단계">
                <div><div class="moon moon-sm moon-crescent"></div><span>초승달<br><small>내 동네</small></span></div>
                <div><div class="moon moon-sm moon-half"></div><span>반달<br><small>주민 20만 명 범위</small></span></div>
                <div><div class="moon moon-sm moon-gibbous"></div><span>차오르는 달<br><small>주민 200만 명 범위</small></span></div>
                <div><div class="moon moon-sm moon-full"></div><span>보름달<br><small>전국</small></span></div>
            </div>
            <%-- 위쪽 막대에도 로그인·회원가입이 있으므로 여기서는 큰 버튼 하나만 (같은 버튼이 두 번 보이지 않게) --%>
            <div class="d-flex flex-wrap align-items-center gap-3 mt-4">
                <a class="btn btn-warning fw-semibold px-4" href="${ctx}/signup">내 동네에 달 띄우러 가기</a>
                <a class="link-light small" href="${ctx}/map">전국 마음 지도 구경하기 →</a>
            </div>
        </section>
    </c:when>
    <c:when test="${not sessionScope.loginUser.hasRegion}">
        <section class="home-hero mb-4">
            <h1 class="fw-bold">반가워요, <c:out value="${sessionScope.loginUser.nickname}"/> 님</h1>
            <p class="mb-3">먼저 내 동네를 정하면 그 동네 하늘에 떠 있는 달을 볼 수 있어요.</p>
            <a class="btn btn-warning fw-semibold" href="${ctx}/me/region">내 동네 정하기</a>
        </section>
    </c:when>
    <c:otherwise>
        <%-- 지금 내 동네 하늘 요약 (HomeService) --%>
        <section class="home-hero mb-4">
            <div class="home-hero-moon moon ${empty home.brightest() ? '' : home.brightest()[0].currentStage.cssClass}" aria-hidden="true"></div>
            <div class="small home-hero-sub"><i class="bi bi-geo-alt-fill"></i> <c:out value="${sessionScope.loginUser.regionName}"/></div>
            <h1 class="fw-bold mb-2">
                <c:choose>
                    <c:when test="${home.visible() == 0}">오늘 밤 우리 동네 하늘은<br>아직 조용해요</c:when>
                    <c:otherwise>지금 우리 동네 하늘에<br>달 <span class="text-warning">${home.visible()}개</span>가 떠 있어요</c:otherwise>
                </c:choose>
            </h1>
            <div class="home-hero-facts">
                <span>다른 동네에서 퍼져 온 달 <strong>${home.fromAway()}개</strong></span>
                <span>최근 24시간 내가 보낸 응원 <strong>${home.sentToday()}번</strong></span>
            </div>
            <div class="d-flex flex-wrap gap-2 mt-3">
                <a class="btn btn-warning fw-semibold" href="${ctx}/feed">동네 피드 보기</a>
                <a class="btn btn-outline-light" href="${ctx}/post/write">🌒 달 띄우기</a>
            </div>
        </section>

        <c:if test="${requestScope.risenCount > 0}">
            <a class="alert alert-warning d-flex align-items-center gap-2 text-decoration-none shadow-sm" href="${ctx}/me/posts">
                <span class="fs-5">🌙</span>
                <span>내 달 <strong>${requestScope.risenCount}개</strong>가 더 높이 차올랐어요. 보관함에서 확인해 보세요.</span>
            </a>
        </c:if>

        <div class="row g-3">
            <div class="col-lg-6">
                <div class="card border-0 shadow-sm h-100">
                    <div class="card-body">
                        <h5 class="fw-bold mb-1">응원을 기다리는 달</h5>
                        <p class="small text-secondary mb-3">곧 저물 것 같은 이웃의 달이에요. 응원 하나면 더 오래 떠 있어요.</p>
                        <c:choose>
                            <c:when test="${empty home.waiting()}">
                                <p class="small text-body-tertiary mb-0">지금은 응원을 기다리는 달이 없어요. 모두 응원했거나 아직 달이 없어요.</p>
                            </c:when>
                            <c:otherwise>
                                <div class="list-group list-group-flush">
                                    <c:forEach var="p" items="${home.waiting()}">
                                        <a class="list-group-item list-group-item-action d-flex gap-3 align-items-center px-0" href="${ctx}/post/view?id=${p.id}">
                                            <div class="moon moon-sm ${p.currentStage.cssClass}" aria-hidden="true"></div>
                                            <div class="flex-grow-1 overflow-hidden">
                                                <div class="text-truncate"><c:out value="${p.content}"/></div>
                                                <small class="text-secondary"><c:out value="${p.originRegionName}"/> · <span class="text-danger-emphasis">${p.expireIn} 뒤 저물어요</span></small>
                                            </div>
                                        </a>
                                    </c:forEach>
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </div>
            <div class="col-lg-6">
                <div class="card border-0 shadow-sm h-100">
                    <div class="card-body">
                        <h5 class="fw-bold mb-1">내 달</h5>
                        <c:choose>
                            <c:when test="${not empty home.myMoon()}">
                                <c:set var="m" value="${home.myMoon()}"/>
                                <p class="small text-secondary mb-3">지금 떠 있는 내 달 중 가장 최근 것이에요.</p>
                                <a class="d-flex gap-3 align-items-center text-decoration-none text-body" href="${ctx}/post/view?id=${m.id}">
                                    <div class="moon ${m.currentStage.cssClass}" aria-hidden="true"></div>
                                    <div class="overflow-hidden">
                                        <div class="fw-semibold">${m.currentStage.emoji} ${m.currentStage.label} · 응원 ${m.cheerCount}</div>
                                        <div class="text-truncate"><c:out value="${m.content}"/></div>
                                        <small class="text-secondary">
                                            <c:choose>
                                                <c:when test="${not empty m.fallIn}">응원이 더 없으면 ${m.fallIn} 뒤 기울어요</c:when>
                                                <c:otherwise>응원이 더 없으면 ${m.expireIn} 뒤 저물어요</c:otherwise>
                                            </c:choose>
                                        </small>
                                    </div>
                                </a>
                                <a class="btn btn-sm btn-outline-dark mt-3" href="${ctx}/me/posts">내 달 보관함</a>
                            </c:when>
                            <c:otherwise>
                                <p class="small text-secondary">지금 떠 있는 내 달이 없어요. 오늘 마음을 하나 띄워 볼까요?</p>
                                <a class="btn btn-sm btn-warning" href="${ctx}/post/write">🌒 달 띄우기</a>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </div>
            <div class="col-lg-6">
                <div class="card border-0 shadow-sm h-100">
                    <div class="card-body">
                        <h5 class="fw-bold mb-1">지금 가장 밝은 달</h5>
                        <p class="small text-secondary mb-3">우리 동네 하늘에서 응원을 가장 많이 받고 있는 달이에요.</p>
                        <c:choose>
                            <c:when test="${empty home.brightest()}"><p class="small text-body-tertiary mb-0">아직 떠 있는 달이 없어요.</p></c:when>
                            <c:otherwise>
                                <div class="list-group list-group-flush">
                                    <c:forEach var="p" items="${home.brightest()}">
                                        <a class="list-group-item list-group-item-action d-flex gap-3 align-items-center px-0" href="${ctx}/post/view?id=${p.id}">
                                            <div class="moon moon-sm ${p.currentStage.cssClass}" aria-hidden="true"></div>
                                            <div class="flex-grow-1 overflow-hidden">
                                                <div class="text-truncate"><c:out value="${p.content}"/></div>
                                                <small class="text-secondary">${p.currentStage.emoji} ${p.currentStage.label} · <c:out value="${p.originRegionName}"/> · 응원 ${p.cheerCount}</small>
                                            </div>
                                        </a>
                                    </c:forEach>
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </div>
            <div class="col-lg-6">
                <div class="row g-3 h-100">
                    <div class="col-6">
                        <a class="card border-0 shadow-sm h-100 text-decoration-none home-tile" href="${ctx}/map?view=local">
                            <div class="card-body">
                                <i class="bi bi-map fs-3"></i>
                                <div class="fw-bold mt-2">마음 지도</div>
                                <small class="text-secondary">우리 동네와 전국 하늘을 지도로 봐요</small>
                            </div>
                        </a>
                    </div>
                    <div class="col-6">
                        <a class="card border-0 shadow-sm h-100 text-decoration-none home-tile" href="${ctx}/ranking">
                            <div class="card-body">
                                <i class="bi bi-trophy fs-3"></i>
                                <div class="fw-bold mt-2">이달의 달</div>
                                <small class="text-secondary">이번 주·이번 달 가장 높이 차오른 달</small>
                            </div>
                        </a>
                    </div>
                </div>
            </div>
        </div>
    </c:otherwise>
</c:choose>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
