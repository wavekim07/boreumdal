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
    document.querySelector('.map-plane').style.maxWidth = Math.round(Math.min(640, 560 * w / h)) + 'px';
    const info = document.getElementById('areaInfo');
    const STAGES = ['', '🌒 초승달', '🌓 반달', '🌔 차오르는 달', '🌕 보름달'];

    // 달 그림 (SVG). level 1~4 = 밝은 부분 1/4~4/4, 0 = 떠 있는 달 없음. 오른쪽부터 차오른다(글 화면의 달과 같은 방향)
    function moonSvg(size, level) {
        const r = size / 2 - 1, c = size / 2;
        let lit = '';
        if (level > 0) {
            const f = level / 4, rx = r * Math.abs(1 - 2 * f), sweep = f > 0.5 ? 1 : 0;
            lit = `<path d="M${c} ${c - r}A${r} ${r} 0 0 1 ${c} ${c + r}A${rx} ${r} 0 0 ${sweep} ${c} ${c - r}Z" fill="#ffe08a"/>`;
        }
        return `<svg width="${size}" height="${size}" viewBox="0 0 ${size} ${size}" aria-hidden="true">`
            + `<circle cx="${c}" cy="${c}" r="${r}" fill="#2b2d42" stroke="${level ? '#ffe08a55' : '#8b8fa866'}"/>${lit}</svg>`;
    }

    function show(a) {
        document.querySelectorAll('.area.selected').forEach(el => el.classList.remove('selected'));
        document.getElementById('area-' + a.code)?.classList.add('selected');
        const name = document.createElement('div');
        name.className = 'fw-bold fs-5 mb-2';
        name.textContent = a.name + (a.mine ? ' (내 동네)' : '');       // 이름은 textContent로 (HTML로 해석하지 않음)
        info.replaceChildren(name);
        const rows = [
            ['지금 떠 있는 달', a.active + '개'],
            ['가장 밝은 달', a.best ? STAGES[a.best] : '없음'],
            ['최근 24시간 응원', a.cheersToday + '번'],
            ['주민 (' + stage.dataset.year + '년)', a.population.toLocaleString('ko-KR') + '명'],
            ['주민 1만 명당 달', a.per10k + '개']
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
        note.textContent = '1만 명당 달은 참여율이 아니에요. 회원 수가 인구에 비례하지 않아요.' + (a.active < 5 ? ' 달이 5개 미만이라 참고만 해 주세요.' : '');
        info.append(note);
    }

    const maxActive = Math.max(1, ...areas.map(a => a.active));
    areas.forEach(a => {
        if (local && a.active === 0 && !a.mine) return;             // 동네 지도는 달이 있는 동과 내 동만
        const size = a.active ? Math.round(24 + 28 * Math.sqrt(a.active / maxActive)) : 14;
        const pin = document.createElement('button');
        pin.type = 'button';
        pin.className = 'pin' + (a.active ? '' : ' empty') + (a.mine ? ' mine' : '');
        pin.style.left = ((a.x - minX) / w * 100) + '%';
        pin.style.top = ((-a.y - minY) / h * 100) + '%';
        pin.setAttribute('aria-label', `${a.name}: 떠 있는 달 ${a.active}개`);
        pin.innerHTML = `<span class="pin-body">${moonSvg(size, a.best)}`
            + `${a.active ? `<span class="pin-count">${a.active}</span>` : ''}`
            + `<span class="pin-beam"></span></span>`;
        const label = document.createElement('span');
        label.className = 'pin-label';
        label.textContent = local ? a.name : a.name.replace(/(특별자치도|특별자치시|특별시|광역시|도)$/, '');
        pin.querySelector('.pin-body').append(label);
        pin.addEventListener('click', () => show(a));
        pins.append(pin);
        document.getElementById('area-' + a.code)?.addEventListener('click', () => show(a));
    });

    // 범례
    const legend = document.getElementById('legend');
    [1, 2, 3, 4].forEach(l => {
        const s = document.createElement('span');
        s.className = 'd-inline-flex align-items-center gap-1';
        s.innerHTML = moonSvg(18, l);
        s.append(STAGES[l].split(' ').slice(1).join(' '));
        legend.append(s);
    });

    // 입체 ↔ 평면
    const tiltBtn = document.getElementById('tiltBtn');
    tiltBtn.addEventListener('click', () => {
        const on = stage.classList.toggle('tilted');
        tiltBtn.setAttribute('aria-pressed', on);
        tiltBtn.classList.toggle('active', on);
    });

    // 끌어서 돌려 보기 (입체일 때만)
    let dragX = null, rz = -12;
    stage.addEventListener('pointerdown', e => { if (stage.classList.contains('tilted') && !e.target.closest('.pin')) dragX = e.clientX; });
    window.addEventListener('pointermove', e => {
        if (dragX === null) return;
        rz = Math.max(-45, Math.min(45, rz + (e.clientX - dragX) * 0.3));
        dragX = e.clientX;
        stage.style.setProperty('--rz', rz + 'deg');
    });
    window.addEventListener('pointerup', () => { dragX = null; });

    // 처음에는 달이 가장 많은 곳(우리 동네 보기면 내 동)을 보여 줌
    const first = areas.find(a => a.mine) || areas.slice().sort((p, q) => q.active - p.active)[0];
    if (first) show(first);
})();
