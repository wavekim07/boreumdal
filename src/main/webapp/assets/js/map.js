// 마음 지도: 지역마다 달을 세우고, 누르면 숫자를 보여 준다. 숫자는 서버가 계산해 넘긴 값(areasData)만 쓴다.
(function () {
    const stage = document.getElementById('mapStage');
    const dataEl = document.getElementById('areasData');
    if (!stage || !dataEl) return;
    const areas = JSON.parse(dataEl.textContent);
    const minX = +stage.dataset.minX, minY = +stage.dataset.minY, w = +stage.dataset.w, h = +stage.dataset.h;
    const local = stage.dataset.view === 'local';
    const pins = document.getElementById('pins');
    // 세로로 긴 지역(구 하나 등)도 기울였을 때 상자 밖으로 나가지 않게 폭을 줄인다
    document.querySelector('.map-plane').style.maxWidth = Math.round(Math.min(local ? 640 : 720, 600 * w / h)) + 'px';
    const info = document.getElementById('areaInfo');
    const STAGES = ['', '🌒 초승달', '🌓 반달', '🌔 차오르는 달', '🌕 보름달'];

    // 달 그림은 moon.js(BoreumMoon.svg)를 함께 쓴다. level 1~4 = 밝은 부분 1/4~4/4, 0 = 떠 있는 달 없음
    function moonSvg(size, level) {
        return `<span class="moon-orb${level ? '' : ' none'}" style="width:${size}px;height:${size}px">${BoreumMoon.svg(level)}</span>`;
    }

    // 지도 경계를 둥글게: 꺾인 선(L)을 각 변의 가운데를 잇는 부드러운 곡선(Q)으로 바꾼다.
    // 점 위치는 그대로라 지역 모양·넓이는 거의 같고 모서리만 둥글어진다.
    function smooth(d) {
        return d.split('Z').filter(t => t.trim()).map(ring => {
            const n = ring.match(/-?\d+(\.\d+)?/g).map(Number), pts = [];
            for (let i = 0; i + 1 < n.length; i += 2) pts.push([n[i], n[i + 1]]);
            if (pts.length < 3) return ring + 'Z';
            const mid = (a, b) => [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2];
            let out = 'M' + mid(pts[pts.length - 1], pts[0]).join(' ');
            for (let i = 0; i < pts.length; i++) {
                const m = mid(pts[i], pts[(i + 1) % pts.length]);
                out += 'Q' + pts[i].join(' ') + ' ' + m.join(' ');
            }
            return out + 'Z';
        }).join('');
    }
    document.querySelectorAll('.map-svg path').forEach(p => p.setAttribute('d', smooth(p.getAttribute('d'))));

    function show(a) {
        document.querySelectorAll('.area.selected, .pin.selected').forEach(el => el.classList.remove('selected'));
        document.getElementById('area-' + a.code)?.classList.add('selected');
        document.querySelector(`.pin[data-code="${a.code}"]`)?.classList.add('selected');
        const name = document.createElement('div');
        name.className = 'fw-bold fs-5 mb-2';
        name.textContent = a.name + (a.mine ? ' (내 동네)' : '');       // 이름은 textContent로 (HTML로 해석하지 않음)
        info.replaceChildren(name);
        const rows = [
            ['지금 떠 있는 달', a.active + '개'],
            ['가장 밝은 달', a.best ? STAGES[a.best] : '없음'],
            ['최근 24시간 응원', a.cheersToday + '번'],
            ['주민 (' + stage.dataset.year + '년)', a.population.toLocaleString('ko-KR') + '명'],
            ['주민 10만 명당 달', a.per100k + '개']
        ];
        if (local && a.myReach) rows.push(['내 최근 달', STAGES[a.myReach].split(' ').slice(1).join(' ') + '부터 보여요']);
        const dl = document.createElement('dl');
        dl.className = 'row small mb-0';
        rows.forEach(([k, v]) => {
            const dt = document.createElement('dt'); dt.className = 'col-6 fw-normal text-secondary'; dt.textContent = k;
            const dd = document.createElement('dd'); dd.className = 'col-6 mb-1 text-end fw-semibold'; dd.textContent = v;
            dl.append(dt, dd);
        });
        info.append(dl);
        const note = document.createElement('div');
        note.className = 'small text-body-tertiary mt-2';
        note.textContent = '10만 명당 달은 참여율이 아니에요. 회원 수가 인구에 비례하지 않아요.' + (a.active < 5 ? ' 달이 5개 미만이라 참고만 해 주세요.' : '');
        info.append(note);
    }

    const maxActive = Math.max(1, ...areas.map(a => a.active));
    const layer = document.createElement('div');
    layer.className = 'pin-layer';
    stage.append(layer);
    const placed = [];
    // 기준점의 지금 화면 위치로 달을 옮긴다. 아래쪽(앞쪽) 달이 위에 겹치게 순서도 정함
    function place() {
        const base = stage.getBoundingClientRect();
        for (const [anchor, pin] of placed) {
            const r = anchor.getBoundingClientRect();
            const x = r.left + r.width / 2 - base.left, y = r.top + r.height / 2 - base.top;
            pin.style.left = x + 'px';
            pin.style.top = y + 'px';
            pin.style.zIndex = Math.round(y);
        }
    }
    // 기울기가 바뀌는 동안(약 1초) 매 프레임 다시 맞춤
    function follow(ms) {
        const end = performance.now() + ms;
        (function tick() { place(); if (performance.now() < end) requestAnimationFrame(tick); })();
    }
    window.addEventListener('resize', place);
    const byCode = {};
    areas.forEach(a => {
        byCode[a.code] = a;
        document.getElementById('area-' + a.code)?.addEventListener('click', () => show(a));   // 달이 없는 곳도 땅을 누르면 숫자
        if (local && a.active === 0 && !a.mine) return;             // 동네 지도는 달이 있는 동과 내 동만 달을 세움
        const size = a.active ? Math.round((local ? 26 : 20) + (local ? 24 : 18) * Math.sqrt(a.active / maxActive)) : 10;
        const left = ((a.x - minX) / w * 100) + '%', top = ((-a.y - minY) / h * 100) + '%';
        // 바닥의 은은한 달빛: 지도 면에 누워 있으므로 기울이면 타원으로 보인다
        if (a.active) {
            const glow = document.createElement('span');
            glow.className = 'pin-glow';
            glow.style.left = left; glow.style.top = top;
            glow.style.setProperty('--g', (size * 1.6) + 'px');
            pins.append(glow);
        }
        // 지도 면 위의 기준점(보이지 않음). 달은 3D 면 밖의 평평한 층에 그리고, 이 점의 화면 위치를 따라간다.
        // (달을 3D 면 안에 세우면 브라우저가 면과 겹치는 부분을 네모나게 잘라 먹는 문제가 있었음)
        const anchor = document.createElement('span');
        anchor.className = 'pin-anchor';
        anchor.style.left = left; anchor.style.top = top;
        pins.append(anchor);
        const pin = document.createElement('button');
        pin.type = 'button';
        // 우리 동네 보기에서 달이 하나뿐인 작은 동은 이름을 숨겨 두고, 올리거나 고를 때만 보여 준다 (이름이 겹쳐 읽기 어려워서)
        const quiet = local && a.active === 1 && a.best < 3 && !a.mine;
        pin.className = 'pin' + (a.active ? '' : ' empty') + (quiet ? ' quiet' : '') + (a.mine ? ' mine' : '');
        pin.style.setProperty('--delay', (Math.abs(a.x + a.y) % 2000) / 1000 + 's');   // 달마다 조금씩 다르게 둥실
        placed.push([anchor, pin]);
        pin.dataset.code = a.code;
        pin.setAttribute('aria-label', `${a.name}: 떠 있는 달 ${a.active}개`);
        pin.innerHTML = `<span class="pin-body"><span class="pin-float">${moonSvg(size, a.best)}`
            + `${a.active ? `<span class="pin-count">${a.active}</span>` : ''}</span></span>`;
        const label = document.createElement('span');
        label.className = 'pin-label';
        label.textContent = local ? a.name : a.name.replace(/(특별자치도|특별자치시|특별시|광역시|도)$/, '');
        pin.querySelector('.pin-body').append(label);
        pin.addEventListener('click', () => show(a));
        layer.append(pin);
    });

    // 땅 위에 마우스를 올리면 어느 지역인지 작은 말풍선으로 (달이 없는 동도 이름을 알 수 있게)
    const tip = document.createElement('div');
    tip.className = 'map-tip';
    tip.hidden = true;
    stage.append(tip);
    stage.addEventListener('pointermove', e => {
        const path = e.target.closest?.('.area');
        const a = path && byCode[path.dataset.code];
        if (!a || dragX !== null) { tip.hidden = true; return; }
        const base = stage.getBoundingClientRect();
        tip.textContent = a.name + (a.active ? ` · 달 ${a.active}개` : ' · 아직 달이 없어요');
        tip.style.left = (e.clientX - base.left) + 'px';
        tip.style.top = (e.clientY - base.top) + 'px';
        tip.hidden = false;
    });
    stage.addEventListener('pointerleave', () => { tip.hidden = true; });

    // 우리 동네 보기: 달이 아직 없는 동을 이름으로 모아 보여 주고, 누르면 그 동을 고른다
    const emptyBox = document.getElementById('emptyAreas');
    if (emptyBox) {
        const empty = areas.filter(a => a.active === 0).sort((p, q) => p.name.localeCompare(q.name, 'ko'));
        if (empty.length) {
            // 동이 많으면 길어지므로 접어 두고, 누르면 펼친다
            const box = document.createElement('details');
            box.className = 'empty-list';
            const title = document.createElement('summary');
            title.className = 'small text-secondary';
            title.textContent = `아직 달이 없는 동 ${empty.length}곳 보기`;
            box.append(title);
            const wrap = document.createElement('div');
            wrap.className = 'd-flex flex-wrap gap-1 mt-2';
            empty.forEach(a => {
                const b = document.createElement('button');
                b.type = 'button';
                b.className = 'empty-chip' + (a.mine ? ' mine' : '');
                b.textContent = a.name;
                b.addEventListener('click', () => show(a));
                wrap.append(b);
            });
            box.append(wrap);
            emptyBox.append(box);
        }
    }

    // 범례
    const legend = document.getElementById('legend');
    [1, 2, 3, 4].forEach(l => {
        const s = document.createElement('span');
        s.className = 'd-inline-flex align-items-center gap-1';
        s.innerHTML = moonSvg(18, l);
        s.append(STAGES[l].split(' ').slice(1).join(' '));
        legend.append(s);
    });

    // 지도는 늘 입체(2.5D)로 보여 준다 (11-30 결정: 평면 전환 버튼 없앰)
    // 끌어서 돌려 보기
    let dragX = null, rz = -12;
    stage.addEventListener('pointerdown', e => { if (stage.classList.contains('tilted') && !e.target.closest('.pin')) dragX = e.clientX; });
    window.addEventListener('pointermove', e => {
        if (dragX === null) return;
        rz = Math.max(-45, Math.min(45, rz + (e.clientX - dragX) * 0.3));
        dragX = e.clientX;
        stage.style.setProperty('--rz', rz + 'deg');
        follow(950);
    });
    window.addEventListener('pointerup', () => { dragX = null; });

    follow(300);
    // 처음에는 달이 가장 많은 곳(우리 동네 보기면 내 동)을 보여 줌
    const first = areas.find(a => a.mine) || areas.slice().sort((p, q) => q.active - p.active)[0];
    if (first) show(first);

    // 전국 보기의 시·도별 표: 줄을 누르면 지도에서 그 시·도를 고른다
    document.querySelectorAll('[data-sido]').forEach(row => {
        const a = areas.find(x => x.name === row.dataset.sido);
        if (!a) return;
        row.classList.add('sido-link');
        row.tabIndex = 0;
        const pick = () => { show(a); stage.scrollIntoView({ behavior: 'smooth', block: 'nearest' }); };
        row.addEventListener('click', pick);
        row.addEventListener('keydown', e => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); pick(); } });
    });
})();
