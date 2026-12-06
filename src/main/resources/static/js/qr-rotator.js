/*
 * Propósito: en la pantalla de proyección, recarga la imagen del QR cada `windowSeconds`,
 * muestra la cuenta regresiva y actualiza el contador de asistentes.
 *
 * Responsabilidad: solo presentación. No calcula tokens (eso lo hace el servidor con el Clock).
 *
 * Entradas: atributos data-* del elemento #projection: data-qr-url, data-token-info-url,
 *           data-count-url, data-window-seconds.
 * Salidas: cambios en el DOM (#qr, #countdown, #countdown-bar, #count, #connection-status).
 *          Las animaciones (fundido del QR nuevo, pulso del contador) son clases CSS que se reinician;
 *          el CSS las desactiva si el sistema pide menos movimiento.
 *
 * Comportamiento ante fallos:
 *   - Error transitorio (sin red, timeout, 5xx del proxy): el QR sigue rotando con el reloj local, se
 *     muestra "Sin conexión, reintentando…" y se vuelve a consultar en la siguiente rotación. Un
 *     microcorte del wifi del salón no debe dejar congelado un QR que a los pocos segundos vence.
 *   - 404 en /token-info: la sesión terminó (cerrada, vencida o ajena). Se detiene todo, se oculta el
 *     QR y se avisa, en lugar de dejar en pantalla una imagen que ya no sirve.
 *
 * Prohibido: while (true), bucles de espera activa o recursión sin fin. Solo setInterval/clearInterval.
 * Depende de: nada (JavaScript del navegador, sin librerías).
 */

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
    // Opcional: sin la barra, la cuenta regresiva sigue funcionando con el número.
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
    // null hasta la primera respuesta: al recargar la página no hay pulso por los asistentes que ya estaban.
    let lastCount = null;

    // Quitar la clase, forzar un reflow y volver a ponerla reinicia la animación CSS aunque ya estuviera puesta.
    const replayAnimation = (element, className) => {
        element.classList.remove(className);
        void element.offsetWidth;
        element.classList.add(className);
    };

    // El error lleva el código HTTP (si lo hubo) para distinguir "la sesión terminó" de un fallo pasajero.
    // redirect: 'error' hace que una sesión HTTP vencida (redirección al login) cuente como fallo.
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
            // Transitorio: se conserva el reloj local y se reintenta en la próxima rotación.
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

    // Un fallo del contador nunca detiene el QR. Si es pasajero, se reintenta en la próxima consulta.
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

    // El navegador sigue mostrando el QR anterior hasta que el nuevo carga; entonces entra con un fundido.
    qr.addEventListener('load', () => replayAnimation(qr, 'qr-fresh'));

    countdownTimer = setInterval(tick, COUNTDOWN_MILLIS);
    countTimer = setInterval(refreshCount, COUNT_REFRESH_MILLIS);
    alignWithServer();
    refreshCount();
});
