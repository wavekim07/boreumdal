<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="week" value="${stats.period() == 'WEEK'}"/>

<div class="d-flex flex-wrap align-items-end justify-content-between gap-2 mb-3">
    <div>
        <h2 class="fw-bold mb-1">${week ? '이번 주의 달' : '이번 달의 달'}</h2>
        <p class="text-secondary mb-0">
            ${stats.from().toLocalDate()} 부터 지금까지 떠오른 달 중에서 가장 높이 차오른 달이에요.
        </p>
    </div>
    <div class="btn-group" role="group" aria-label="기간">
        <a class="btn btn-sm ${week ? 'btn-dark' : 'btn-outline-dark'}" href="${ctx}/ranking?period=week">이번 주</a>
        <a class="btn btn-sm ${week ? 'btn-outline-dark' : 'btn-dark'}" href="${ctx}/ranking?period=month">이번 달</a>
    </div>
</div>

<div class="row g-3 mb-4">
    <div class="col-4"><div class="stat-tile"><div class="stat-label">떠오른 달</div><div class="stat-value"><fmt:formatNumber value="${stats.posts()}"/></div></div></div>
    <div class="col-4"><div class="stat-tile"><div class="stat-label">보낸 응원</div><div class="stat-value"><fmt:formatNumber value="${stats.cheers()}"/></div></div></div>
    <div class="col-4"><div class="stat-tile"><div class="stat-label">🌕 보름달까지</div><div class="stat-value"><fmt:formatNumber value="${stats.fullCount()}"/></div></div></div>
</div>

<h5 class="fw-bold">가장 높이 차오른 달</h5>
<c:choose>
    <c:when test="${empty stats.top()}">
        <div class="card border-0 shadow-sm mb-4"><div class="card-body text-center py-5 text-secondary">아직 이 기간에 떠오른 달이 없어요.</div></div>
    </c:when>
    <c:otherwise>
        <ol class="list-group list-group-numbered shadow-sm mb-2 rank-list">
            <c:forEach var="r" items="${stats.top()}">
                <li class="list-group-item d-flex gap-3 align-items-center py-3 ${r.rank() <= 3 ? 'rank-top' : ''}">
                    <div class="moon moon-sm ${r.post().maxStageEnum.cssClass} flex-shrink-0" aria-hidden="true"></div>
                    <div class="flex-grow-1 overflow-hidden">
                        <c:choose>
                            <c:when test="${r.canView()}">
                                <a class="text-truncate d-block text-body text-decoration-none" href="${ctx}/post/view?id=${r.post().id}"><c:out value="${r.post().content}"/></a>
                            </c:when>
                            <c:otherwise>
                                <span class="text-truncate d-block text-secondary"><i class="bi bi-lock"></i> 아직 우리 동네까지 오지 않은 달이에요</span>
                            </c:otherwise>
                        </c:choose>
                        <small class="text-secondary">
                            최고 ${r.post().maxStageEnum.emoji} ${r.post().maxStageEnum.label} ·
                            응원 ${r.post().cheerCount} · <c:out value="${r.area()}"/>
                            <c:if test="${r.post().expired}"> · 저문 달</c:if>
                        </small>
                    </div>
                </li>
            </c:forEach>
        </ol>
        <p class="small text-secondary mb-4">순위는 최고로 차오른 단계, 받은 응원 수, 먼저 떠오른 순서로 정해요. 순위에는 동 이름 대신 시·군·구까지만 보여요.</p>
    </c:otherwise>
</c:choose>

<div class="row g-3">
    <div class="col-lg-6">
        <div class="card border-0 shadow-sm h-100"><div class="card-body">
            <h6 class="fw-bold mb-1">달의 여정</h6>
            <p class="small text-secondary">${week ? '이번 주' : '이번 달'}에 떠오른 달 ${stats.posts()}개가 어디까지 차올랐는지</p>
            <c:set var="stageNames" value="${['', '초승달', '반달', '차오르는 달', '보름달']}"/>
            <c:set var="stageCls" value="${['', 'moon-crescent', 'moon-half', 'moon-gibbous', 'moon-full']}"/>
            <ul class="list-unstyled journey mb-2">
                <c:forEach var="k" begin="1" end="4">
                    <li class="journey-row">
                        <span class="moon moon-sm ${stageCls[k]}" aria-hidden="true"></span>
                        <span class="journey-name">${stageNames[k]}${k > 1 ? '까지' : ''}</span>
                        <div class="journey-track"><div class="journey-bar" style="width: ${stats.journeyPercent(k)}%"></div></div>
                        <span class="journey-num">${stats.journey()[k]}개 <small class="text-secondary">${stats.journeyPercent(k)}%</small></span>
                    </li>
                </c:forEach>
            </ul>
            <p class="small text-body-tertiary mb-0">각 달이 지금까지 도달한 가장 높은 단계 기준이에요. 최근에 떠오른 달은 아직 차오르는 중일 수 있어요.</p>
        </div></div>
    </div>
    <div class="col-lg-6">
        <div class="card border-0 shadow-sm h-100"><div class="card-body">
            <h6 class="fw-bold mb-1">함께한 마음</h6>
            <p class="small text-secondary">${week ? '이번 주' : '이번 달'} 이웃들이 주고받은 마음</p>
            <div class="row text-center g-2 mb-3">
                <div class="col-4"><div class="together-num">${stats.together().cheerers()}</div><div class="small text-secondary">응원한 이웃</div></div>
                <div class="col-4"><div class="together-num">${stats.together().cheeredPosts()}</div><div class="small text-secondary">응원받은 달</div></div>
                <div class="col-4"><div class="together-num">${stats.together().comments()}</div><div class="small text-secondary">오간 댓글</div></div>
            </div>
            <p class="mb-0">
                <c:choose>
                    <c:when test="${stats.together().cheerers() == 0 and stats.together().comments() == 0}">아직 오간 마음이 없어요. 첫 응원을 보내 보세요.</c:when>
                    <c:otherwise>${week ? '이번 주' : '이번 달'} 이웃 ${stats.together().cheerers()}명이 달 ${stats.together().cheeredPosts()}개에 응원을 보냈고, 댓글 ${stats.together().comments()}개가 오갔어요.</c:otherwise>
                </c:choose>
            </p>
        </div></div>
    </div>
    <div class="col-12">
        <div class="card border-0 shadow-sm"><div class="card-body">
            <h6 class="fw-bold mb-1">시·도별 달</h6>
            <p class="small text-secondary">글이 처음 떠오른 곳 기준</p>
            <div class="table-responsive">
            <table class="table table-sm align-middle mb-0">
                <thead><tr><th>시·도</th><th class="text-end">떠오른 달</th><th class="text-end">평균 최고 단계</th><th class="text-end">보름달 비율</th></tr></thead>
                <tbody>
                <c:forEach var="g" items="${stats.bySido()}">
                    <tr class="${g.small() ? 'text-body-tertiary' : ''}">
                        <td><c:out value="${g.name()}"/></td>
                        <td class="text-end">${g.posts()}</td>
                        <td class="text-end">${g.avgMaxStage()}</td>
                        <td class="text-end">${g.fullPercent()}%</td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
            </div>
        </div></div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
