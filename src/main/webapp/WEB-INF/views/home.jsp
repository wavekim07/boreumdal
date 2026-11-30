<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<div class="home-soft">

<c:choose>
    <c:when test="${empty sessionScope.loginUser}">
        <%-- 처음 온 사람용 안내: 규칙을 3줄로, 달 4단계를 그림으로 --%>
        <section class="intro mb-4">
            <span class="sky-stars" aria-hidden="true"></span>
            <%-- 초승달부터 보름달까지 천천히 차오르는 달 (아래 스크립트가 class를 바꾸면 moon.js가 부드럽게 다시 그림) --%>
            <div class="intro-moon moon moon-crescent" data-fill-loop aria-hidden="true"></div>
            <h1 class="fw-bold">오늘 밤, 누군가의 달을<br>함께 채워 주세요</h1>
            <p class="intro-lead">말하기 어려운 하루를 이름 없이 띄우면, 이웃의 응원이 모여 더 멀리 비춰 줘요.<br>응원이 멈추면 달은 조용히 저물어요.</p>
            <ol class="intro-steps">
                <li><strong>달을 띄워요.</strong> 글은 내 동네에만 초승달로 떠올라요.</li>
                <li><strong>이웃이 응원해요.</strong> 응원이 모이면 달이 차오르고, 가까운 동네부터 차례로 퍼져요.</li>
                <li><strong>응원이 끊기면 저물어요.</strong> 달빛(응원)은 12시간마다 절반이 돼요. 그래서 지금 마음이 모이는 이야기만 하늘에 남아요.</li>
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
            <p class="home-slogan mb-2">오늘 밤, 누군가의 달을 함께 채워 주세요</p>
            <p class="mb-3">먼저 내 동네를 정하면 그 동네 하늘에 떠 있는 달을 볼 수 있어요.</p>
            <a class="btn btn-warning fw-semibold" href="${ctx}/me/region">내 동네 정하기</a>
        </section>
    </c:when>
    <c:otherwise>
        <%-- 지금 내 동네 하늘 요약 (HomeService) --%>
        <section class="home-hero mb-4">
            <span class="sky-stars" aria-hidden="true"></span>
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
            <p class="home-slogan mt-3 mb-0">오늘 밤, 누군가의 달을 함께 채워 주세요</p>
        </section>

        <%-- 처음 온 사람이 "왜 응원하지?"를 알 수 있게 접이식 안내. 펼침 여부는 이 브라우저에만 기억 --%>
        <details class="home-about card border-0 shadow-sm mb-4" id="homeAbout">
            <summary class="card-body py-3"><i class="bi bi-question-circle"></i> 처음이에요? 보름달은 이렇게 움직여요</summary>
            <div class="card-body pt-0">
                <p class="mb-2">말하기 어려운 하루를 이름 없이 띄우면, 이웃의 응원이 모여 더 멀리 비춰 줘요.</p>
                <ol class="mb-0 small">
                    <li><strong>달을 띄워요.</strong> 글은 내 동네에만 초승달로 떠올라요.</li>
                    <li><strong>이웃이 응원해요.</strong> 응원이 모이면 달이 차오르고, 가까운 동네부터 주민 20만 명, 200만 명, 전국으로 퍼져요.</li>
                    <li><strong>응원이 끊기면 저물어요.</strong> 달빛(응원)은 12시간마다 절반이 돼요. 그래서 지금 마음이 모이는 이야기만 하늘에 남아요.</li>
                </ol>
            </div>
        </details>
        <script>
            (function () {
                const d = document.getElementById('homeAbout');
                try { d.open = localStorage.getItem('boreum.about') !== 'closed'; } catch (e) { d.open = true; }
                d.addEventListener('toggle', () => { try { localStorage.setItem('boreum.about', d.open ? 'open' : 'closed'); } catch (e) {} });
            })();
        </script>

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
                        <h5 class="fw-bold mb-1 soft-title"><span class="soft-icon tone-peach"><i class="bi bi-hourglass-split"></i></span>응원을 기다리는 달</h5>
                        <p class="small text-secondary mb-3">곧 저물 것 같은 이웃의 달이에요. 응원 하나면 더 오래 떠 있어요.</p>
                        <c:choose>
                            <c:when test="${empty home.waiting()}">
                                <div class="home-empty"><i class="bi bi-check2-circle"></i><span>지금은 응원을 기다리는 달이 없어요.<br>모두 응원했거나 아직 달이 없어요.</span></div>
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
                        <h5 class="fw-bold mb-1 soft-title"><span class="soft-icon tone-cream"><i class="bi bi-moon-stars"></i></span>내 달</h5>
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
                                <div class="home-empty">
                                    <div class="moon moon-sm moon-ghost" aria-hidden="true"></div>
                                    <span>지금 떠 있는 내 달이 없어요.<br>오늘 마음을 하나 띄워 볼까요?</span>
                                    <a class="btn btn-sm btn-warning" href="${ctx}/post/write">🌒 달 띄우기</a>
                                </div>
                            </c:otherwise>
                        </c:choose>
                    </div>
                </div>
            </div>
            <div class="col-lg-6">
                <div class="card border-0 shadow-sm h-100">
                    <div class="card-body">
                        <h5 class="fw-bold mb-1 soft-title"><span class="soft-icon tone-lilac"><i class="bi bi-stars"></i></span>지금 가장 밝은 달</h5>
                        <p class="small text-secondary mb-3">우리 동네 하늘에서 응원을 가장 많이 받고 있는 달이에요.</p>
                        <c:choose>
                            <c:when test="${empty home.brightest()}"><div class="home-empty"><i class="bi bi-moon-stars"></i><span>아직 떠 있는 달이 없어요.</span></div></c:when>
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
                                <span class="soft-icon big tone-mint"><i class="bi bi-map"></i></span>
                                <div class="fw-bold mt-2">마음 지도</div>
                                <small class="text-secondary">우리 동네와 전국 하늘을 지도로 봐요</small>
                            </div>
                        </a>
                    </div>
                    <div class="col-6">
                        <a class="card border-0 shadow-sm h-100 text-decoration-none home-tile" href="${ctx}/ranking">
                            <div class="card-body">
                                <span class="soft-icon big tone-lilac"><i class="bi bi-trophy"></i></span>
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

</div>
<script>
    // 로그인 전 첫 화면의 달: 초승달 → 반달 → 차오르는 달 → 보름달을 천천히 반복
    (function () {
        const m = document.querySelector('[data-fill-loop]');
        if (!m || matchMedia('(prefers-reduced-motion: reduce)').matches) { m && (m.className = 'intro-moon moon moon-full'); return; }
        const steps = ['moon-crescent', 'moon-half', 'moon-gibbous', 'moon-full'];
        let i = 0;
        setInterval(() => {
            i = (i + 1) % (steps.length + 1);          // 보름달에서 한 박자 더 머문 뒤 다시 초승달로
            if (i < steps.length) m.className = 'intro-moon moon ' + steps[i];
        }, 1400);
    })();
</script>
<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
