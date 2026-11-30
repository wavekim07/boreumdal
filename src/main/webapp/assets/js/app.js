// 보름달 공통 스크립트

// 응원 버튼: Fetch로 POST → 서버가 계산한 단계·달빛 점수(JSON)를 받아 달 모양만 바꾼다.
// 최종 값은 서버가 정하고, 브라우저는 표시만 한다.
(function () {
    const btn = document.getElementById('cheerBtn');
    if (!btn) return;
    const msg = document.getElementById('cheerMsg');

    btn.addEventListener('click', async () => {
        btn.disabled = true;
        try {
            const res = await fetch(btn.dataset.url, {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                body: new URLSearchParams({ postId: btn.dataset.postId })
            });
            const data = await res.json();
            msg.textContent = data.message;
            if (!data.ok) return;

            const moon = document.getElementById('moon');
            moon.className = 'moon ' + data.stageCss;            // CSS transition으로 달이 차오름
            if (data.rose) moon.classList.add('moon-rise');
            document.getElementById('stageLabel').textContent = data.stageLabel;
            document.getElementById('cheerCount').textContent = data.cheerCount;
            document.getElementById('score').textContent = data.score;
            // 남은 시간도 서버가 다시 계산한 값으로 바꿈
            const fallPart = document.getElementById('fallPart');
            if (fallPart) {
                fallPart.classList.toggle('d-none', !data.fallIn);
                if (data.fallIn) {
                    document.getElementById('fallIn').textContent = data.fallIn;
                    document.getElementById('lowerLabel').textContent = data.lowerLabel;
                }
                document.getElementById('expireIn').textContent = data.expireIn;
            }
            btn.textContent = '🌙 응원했어요';
        } catch (e) {
            msg.textContent = '응원을 보내지 못했어요. 잠시 후 다시 시도해 주세요.';
            btn.disabled = false;
        }
    });
})();

// 동네 피드의 응원 버튼: 글 상세와 같은 /post/cheer 를 부르고, 그 카드의 달·단계·응원 수만 바꾼다.
(function () {
    document.querySelectorAll('.feed-card [data-cheer-url]').forEach(btn => {
        btn.addEventListener('click', async () => {
            const card = btn.closest('.feed-card');
            const msg = card.querySelector('[data-feed-msg]');
            btn.disabled = true;
            try {
                const res = await fetch(btn.dataset.cheerUrl, {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                    body: new URLSearchParams({ postId: card.dataset.postId })
                });
                const data = await res.json();
                if (!data.ok) { msg.textContent = data.message; btn.disabled = false; return; }
                const moon = card.querySelector('[data-feed-moon]');
                moon.className = 'moon moon-sm ' + data.stageCss;
                card.querySelector('[data-feed-stage]').textContent = data.stageLabel;
                btn.classList.add('done');
                btn.innerHTML = '🌙 응원했어요 <b></b>';
                btn.querySelector('b').textContent = data.cheerCount;
                msg.textContent = data.rose ? data.message : '';
            } catch (e) {
                msg.textContent = '응원을 보내지 못했어요. 잠시 후 다시 시도해 주세요.';
                btn.disabled = false;
            }
        });
    });
})();
