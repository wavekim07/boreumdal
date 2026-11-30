<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/WEB-INF/views/common/header.jsp"/>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<div class="d-flex flex-wrap align-items-end justify-content-between gap-2 mb-3">
    <div>
        <h2 class="fw-bold mb-1">마음 지도</h2>
        <p class="text-secondary mb-0">
            <c:choose>
                <c:when test="${view == 'local'}">우리 동네 하늘에 떠 있는 달이에요. 달이나 땅을 누르면 숫자를 볼 수 있어요.</c:when>
                <c:otherwise>지금 전국 하늘에 떠 있는 달이에요. 시·도 위의 달이나 땅을 눌러 보세요.</c:otherwise>
            </c:choose>
        </p>
    </div>
    <div class="btn-group" role="group" aria-label="지도 범위">
        <a class="btn btn-sm ${view == 'nation' ? 'btn-dark' : 'btn-outline-dark'}" href="${ctx}/map">전국</a>
        <a class="btn btn-sm ${view == 'local' ? 'btn-dark' : 'btn-outline-dark'}" href="${ctx}/map?view=local">우리 동네</a>
    </div>
</div>

<c:choose>
    <c:when test="${localUnavailable == 'login'}">
        <div class="alert alert-light border">우리 동네 지도는 <a href="${ctx}/login">로그인</a>하면 볼 수 있어요.</div>
    </c:when>
    <c:when test="${localUnavailable == 'region'}">
        <div class="alert alert-warning">먼저 <a href="${ctx}/me/region">내 동네를 설정</a>해 주세요.</div>
    </c:when>
    <c:otherwise>
<div class="row g-3">
    <div class="col-lg-8">
        <%-- 지도: SVG 경계(UTM-K 미터, y 뒤집음)를 CSS 3D로 비스듬히 눕히고, 달은 그 위에 세워 둔다 --%>
        <div id="mapStage" class="map-stage tilted" data-min-x="${map.minX()}" data-min-y="${map.minY()}"
             data-w="${map.width()}" data-h="${map.height()}" data-view="${view}" data-year="${map.baseYear()}">
            <div class="map-plane" style="aspect-ratio: ${map.width()} / ${map.height()};">
                <svg class="map-svg" viewBox="${map.minX()} ${map.minY()} ${map.width()} ${map.height()}"
                     preserveAspectRatio="none" role="img" aria-label="${view == 'local' ? '우리 동네 지도' : '전국 시도 지도'}">
                    <%-- 옆면: 같은 모양을 조금 아래로 그려 땅의 두께처럼 보이게 --%>
                    <g class="map-side" transform="translate(0 ${map.height() * 0.012})">
                        <c:forEach var="a" items="${map.areas()}"><path d="${a.path}" fill-rule="evenodd"/></c:forEach>
                    </g>
                    <g class="map-top">
                        <c:forEach var="a" items="${map.areas()}">
                            <path id="area-${a.code}" data-code="${a.code}" d="${a.path}" fill-rule="evenodd"
                                  class="area ${a.mine ? 'mine' : ''} ${a.myReach > 0 ? 'reach-'.concat(a.myReach) : ''}"
                                  style="--heat: ${a.active > 0 ? (a.active > 9 ? 100 : 35 + a.active * 6.5) : 0}%"/>
                        </c:forEach>
                    </g>
                    <c:if test="${not empty map.outline()}">
                        <path class="map-outline" d="${map.outline()}" fill="none" fill-rule="evenodd"/>
                    </c:if>
                </svg>
                <div id="pins" class="map-pins"></div>
            </div>
        </div>
    </div>
    <div class="col-lg-4">
        <div class="card border-0 shadow-sm mb-3">
            <div class="card-body">
                <div class="small text-secondary">${view == 'local' ? '우리 구에서' : '전국에서'} 지금 떠 있는 달</div>
                <div class="fs-3 fw-bold"><fmt:formatNumber value="${map.totalActive()}"/>개</div>
                <c:if test="${view == 'local'}">
                    <div class="small">다른 동네에서 퍼져 와 지금 내 동네에 보이는 달 <strong>${map.arrived()}개</strong></div>
                </c:if>
                <div class="d-flex gap-3 mt-2 small text-secondary map-legend" id="legend"></div>
                <c:if test="${view == 'local'}"><div id="emptyAreas" class="mt-3"></div></c:if>
            </div>
        </div>
        <div class="card border-0 shadow-sm mb-3">
            <div class="card-body" id="areaInfo" aria-live="polite">
                <div class="text-secondary small">지도에서 달을 누르면 그 지역의 숫자가 여기 나와요.</div>
            </div>
        </div>
        <%-- 전국 보기: 이번 달 시·도별 달 (이달의 달 화면에서 옮겨 옴, StatsService.bySido) --%>
        <c:if test="${view == 'nation' and not empty bySido}">
            <div class="card border-0 shadow-sm">
                <div class="card-body">
                    <div class="fw-semibold mb-1">이번 달 시·도별 달</div>
                    <div class="small text-secondary mb-2">글이 처음 떠오른 곳 기준이에요. 줄을 누르면 지도에서 보여 줘요.</div>
                    <table class="table table-sm align-middle small mb-0 sido-table">
                        <thead><tr><th>시·도</th><th class="text-end">달</th><th class="text-end">평균 단계</th><th class="text-end">보름달</th></tr></thead>
                        <tbody>
                        <c:forEach var="g" items="${bySido}">
                            <tr data-sido="${g.name()}" class="${g.small() ? 'text-body-tertiary' : ''}">
                                <td><c:out value="${g.name()}"/></td>
                                <td class="text-end">${g.posts()}</td>
                                <td class="text-end">${g.avgMaxStage()}</td>
                                <td class="text-end">${g.fullPercent()}%</td>
                            </tr>
                        </c:forEach>
                        </tbody>
                    </table>
                    <div class="small text-body-tertiary mt-2">흐린 줄은 달이 5개 미만이라 참고만 해 주세요.</div>
                </div>
            </div>
        </c:if>
        <c:if test="${view == 'local'}">
            <div class="card border-0 shadow-sm">
                <div class="card-body">
                    <div class="fw-semibold mb-1">내 최근 달이 보이는 곳</div>
                    <c:choose>
                        <c:when test="${not empty map.myLatest()}">
                            <div class="small text-secondary mb-2">
                                ${map.myLatest().currentStage.emoji} ${map.myLatest().currentStage.label} ·
                                응원 ${map.myLatest().cheerCount} · ${map.myLatest().expireIn} 뒤 저물어요
                            </div>
                            <div class="d-flex flex-wrap gap-2 small mb-2">
                                <span><span class="swatch reach-1"></span>초승달부터</span>
                                <span><span class="swatch reach-2"></span>반달부터</span>
                                <span><span class="swatch reach-3"></span>차오르는 달부터</span>
                            </div>
                            <a class="btn btn-sm btn-outline-dark" href="${ctx}/post/view?id=${map.myLatest().id}">내 글 보기</a>
                        </c:when>
                        <c:otherwise>
                            <div class="small text-secondary mb-2">지금 떠 있는 내 달이 없어요.</div>
                            <a class="btn btn-sm btn-warning" href="${ctx}/post/write">🌒 달 띄우기</a>
                        </c:otherwise>
                    </c:choose>
                </div>
            </div>
        </c:if>
    </div>
</div>
<script id="areasData" type="application/json">${areasJson}</script>
    </c:otherwise>
</c:choose>

<script src="${ctx}/assets/js/map.js?v=${applicationScope.assetVer}"></script>
<jsp:include page="/WEB-INF/views/common/footer.jsp"/>
