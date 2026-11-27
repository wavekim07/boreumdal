// 달 그림 (피드·글 보기·첫 화면·이달의 달·마음 지도가 함께 씀)
// <div class="moon moon-half"> 처럼 단계 클래스만 붙이면 그 안에 둥근 SVG 달을 그린다.
// 밝은 부분은 오른쪽부터 차오르고, 경계(명암선)는 타원 곡선 + 살짝 흐림으로 부드럽게 보이게 한다.
(function () {
    const LEVEL = { 'moon-crescent': 1, 'moon-half': 2, 'moon-gibbous': 3, 'moon-full': 4 };
    let seq = 0, defsReady = false;

    // 모든 달이 함께 쓰는 색(그라데이션)과 흐림 효과를 한 번만 정의
    function ensureDefs() {
        if (defsReady) return;
        defsReady = true;
        document.body.insertAdjacentHTML('beforeend',
            '<svg width="0" height="0" style="position:absolute" aria-hidden="true" focusable="false"><defs>'
            + '<radialGradient id="moonLit" cx="65%" cy="35%" r="75%"><stop offset="0" stop-color="#fff6d6"/><stop offset=".55" stop-color="#ffe7a3"/><stop offset="1" stop-color="#f5c96a"/></radialGradient>'
            + '<radialGradient id="moonDark" cx="40%" cy="35%" r="80%"><stop offset="0" stop-color="#4a4f86"/><stop offset="1" stop-color="#2a2d55"/></radialGradient>'
            + '<filter id="moonSoft" x="-10%" y="-10%" width="120%" height="120%"><feGaussianBlur stdDeviation="1.4"/></filter>'
            + '</defs></svg>');
    }

    // 밝은 부분 모양. f = 0~1 (0 어둠, .5 반달, 1 보름달)
    function litPath(f) {
        const rx = 50 * Math.abs(1 - 2 * f), sweep = f > 0.5 ? 1 : 0;
        return `M50 0A50 50 0 0 1 50 100A${rx.toFixed(2)} 50 0 0 ${sweep} 50 0Z`;
    }

    /** 달 SVG 문자열. 크기는 감싸는 요소를 따른다(100% × 100%). level 0~4 */
    function svg(level) {
        ensureDefs();
        const id = 'moonClip' + (++seq), f = level / 4;
        return `<svg class="moon-svg" viewBox="0 0 100 100" width="100%" height="100%" aria-hidden="true" focusable="false">`
            + `<defs><clipPath id="${id}"><circle cx="50" cy="50" r="50"/></clipPath></defs>`
            + `<g clip-path="url(#${id})"><circle cx="50" cy="50" r="50" fill="url(#moonDark)"/>`
            + `<path class="moon-lit" d="${litPath(f)}" fill="url(#moonLit)" filter="url(#moonSoft)"${level ? '' : ' opacity="0"'}/>`
            + `<circle cx="69" cy="41" r="6.5" fill="#e9c76a" opacity="${level ? .35 : 0}"/>`
            + `<circle cx="57.5" cy="69" r="4" fill="#e9c76a" opacity="${level ? .3 : 0}"/>`
            + `</g></svg>`;
    }

    function levelOf(el) {
        for (const c of el.classList) if (LEVEL[c]) return LEVEL[c];
        return 0;
    }

    // 단계가 바뀌면(응원) 밝은 부분이 0.8초 동안 부드럽게 차오른다
    function animate(el, from, to) {
        const path = el.querySelector('.moon-lit');
        if (!path) return;
        const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
        const start = performance.now(), dur = reduce ? 0 : 800;
        path.setAttribute('opacity', 1);
        (function tick(now) {
            const t = dur ? Math.min(1, (now - start) / dur) : 1, e = 1 - Math.pow(1 - t, 3);
            path.setAttribute('d', litPath((from + (to - from) * e) / 4));
            if (t < 1) requestAnimationFrame(tick);
        })(start);
    }

    function render(el) {
        const level = levelOf(el);
        if (el.dataset.level === undefined) {
            el.innerHTML = svg(level);
        } else if (+el.dataset.level !== level) {
            animate(el, +el.dataset.level, level);
        }
        el.dataset.level = level;
    }

    function init() {
        document.querySelectorAll('.moon').forEach(el => {
            render(el);
            // app.js가 class를 바꾸면 다시 그림
            new MutationObserver(() => render(el)).observe(el, { attributes: true, attributeFilter: ['class'] });
        });
    }

    window.BoreumMoon = { svg };
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
    else init();
})();
