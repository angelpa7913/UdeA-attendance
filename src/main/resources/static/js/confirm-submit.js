/*
 * Propósito: en la pantalla de confirmar asistencia, evita un doble toque en "Registrar mi asistencia".
 *
 * Responsabilidad: solo presentación. Al enviar el formulario desactiva el botón y cambia su texto por
 * el de data-busy-text. No es una defensa: el servidor ya trata un segundo registro como
 * "Ya habías registrado tu asistencia". Si este script no carga, el formulario funciona igual.
 *
 * Entradas: #confirm-form, su botón de envío (data-busy-text) y el .button-label del botón.
 * Depende de: nada (JavaScript del navegador, sin librerías).
 */

document.addEventListener('DOMContentLoaded', () => {
    const form = document.getElementById('confirm-form');
    const button = form && form.querySelector('button[type="submit"]');
    const label = button && button.querySelector('.button-label');
    if (!form || !button || !label) {
        return;
    }

    const originalText = label.textContent;

    // Desactivarlo dentro del evento submit no cancela el envío: el navegador ya lo tomó.
    form.addEventListener('submit', () => {
        button.disabled = true;
        label.textContent = button.dataset.busyText || originalText;
    });

    // Al volver con el botón "atrás", el navegador puede restaurar la página tal cual (bfcache):
    // se reactiva el botón para que no quede bloqueado.
    window.addEventListener('pageshow', (event) => {
        if (event.persisted) {
            button.disabled = false;
            label.textContent = originalText;
        }
    });
});
