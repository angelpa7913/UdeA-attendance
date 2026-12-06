/*
 * Propósito: cierra el menú de usuario del encabezado (<details class="user-menu">) al hacer clic
 * fuera de él o al pulsar Esc.
 *
 * Responsabilidad: solo presentación. Abrir y cerrar con el círculo de la inicial ya funciona sin
 * JavaScript (es un <details>); si este script no carga, el menú sigue funcionando así.
 * Se carga en todas las páginas desde fragments/layout.html; si la página no tiene menú, no hace nada.
 *
 * Depende de: nada (JavaScript del navegador, sin librerías).
 */

document.addEventListener('DOMContentLoaded', () => {
    const menu = document.querySelector('.user-menu');
    if (!menu) {
        return;
    }

    document.addEventListener('click', (event) => {
        if (menu.open && !menu.contains(event.target)) {
            menu.open = false;
        }
    });

    // Esc cierra el menú y devuelve el foco al círculo, para seguir navegando con el teclado.
    document.addEventListener('keydown', (event) => {
        if (event.key === 'Escape' && menu.open) {
            menu.open = false;
            menu.querySelector('summary').focus();
        }
    });
});
