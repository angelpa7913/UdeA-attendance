document.addEventListener('DOMContentLoaded', () => {
    const COUNTDOWN_MILLIS = 1000;
    const COUNT_REFRESH_MILLIS = 5000;
    const HTTP_NOT_FOUND = 404;
    const OFFLINE_MESSAGE = 'Sin conexión con el servidor, reintentando… Si no se resuelve, recarga la página.';
    const ENDED_MESSAGE = 'La sesión de asistencia terminó: ya no se aceptan registros.';

    const projection = document.getElementById('projection');
    const qr = document.getElementById('qr');
    const countdown = document.getElementById('countdown');
    const count = document.getElementById('count');
    const status = document.getElementById('connection-status');
    const countdownBar = document.getElementById('countdown-bar');
    if (!projection || !qr || !countdown || !count || !status) {
        return;
    }

    const { qrUrl, tokenInfoUrl, countUrl } = projection.dataset;
    const windowSeconds = Number(projection.dataset.windowSeconds);
    if (!qrUrl || !tokenInfoUrl || !countUrl || !(windowSeconds > 0)) {
        return;
    }

    let remaining = windowSeconds;
    let countdownTimer;
    let countTimer;
    let lastCount = null;

    const replayAnimation = (element, className) => {
        element.classList.remove(className);
        void element.offsetWidth;
        element.classList.add(className);
    };

    const fetchJson = async (url) => {
        const response = await fetch(url, { cache: 'no-store', redirect: 'error' });
        if (!response.ok) {
            const error = new Error(`HTTP ${response.status}`);
            error.status = response.status;
            throw error;
        }
        return response.json();
    };

    const showStatus = (message) => {
        status.textContent = message;
        status.hidden = false;
    };

    const hideStatus = () => {
        status.hidden = true;
        status.textContent = '';
    };

    const endSession = () => {
        clearInterval(countdownTimer);
        clearInterval(countTimer);
        qr.hidden = true;
        countdown.textContent = '–';
        if (countdownBar) {
            countdownBar.value = 0;
        }
        showStatus(ENDED_MESSAGE);
    };

    const render = () => {
        countdown.textContent = String(remaining);
        if (countdownBar) {
            countdownBar.value = remaining;
        }
    };

    const alignWithServer = async () => {
        try {
            const { expiresAt } = await fetchJson(tokenInfoUrl);
            const seconds = Math.ceil((Date.parse(expiresAt) - Date.now()) / COUNTDOWN_MILLIS);
            remaining = Math.min(Math.max(seconds, 1), windowSeconds);
            hideStatus();
            render();
        } catch (error) {
            if (error.status === HTTP_NOT_FOUND) {
                endSession();
                return;
            }
            showStatus(OFFLINE_MESSAGE);
        }
    };

    const refreshQr = () => {
        qr.src = `${qrUrl}?v=${Date.now()}`;
        alignWithServer();
    };

    const tick = () => {
        remaining -= 1;
        if (remaining <= 0) {
            remaining = windowSeconds;
            refreshQr();
        }
        render();
    };

    const refreshCount = async () => {
        try {
            const data = await fetchJson(countUrl);
            count.textContent = String(data.count);
            if (lastCount !== null && data.count > lastCount) {
                replayAnimation(count, 'count-bump');
            }
            lastCount = data.count;
        } catch (error) {
            if (error.status === HTTP_NOT_FOUND) {
                clearInterval(countTimer);
            }
        }
    };

    qr.addEventListener('load', () => replayAnimation(qr, 'qr-fresh'));

    countdownTimer = setInterval(tick, COUNTDOWN_MILLIS);
    countTimer = setInterval(refreshCount, COUNT_REFRESH_MILLIS);
    alignWithServer();
    refreshCount();
});
