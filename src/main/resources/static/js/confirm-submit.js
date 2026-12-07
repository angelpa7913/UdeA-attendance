document.addEventListener('DOMContentLoaded', () => {
    const form = document.getElementById('confirm-form');
    const button = form && form.querySelector('button[type="submit"]');
    const label = button && button.querySelector('.button-label');
    if (!form || !button || !label) {
        return;
    }

    const originalText = label.textContent;

    form.addEventListener('submit', () => {
        button.disabled = true;
        label.textContent = button.dataset.busyText || originalText;
    });

    window.addEventListener('pageshow', (event) => {
        if (event.persisted) {
            button.disabled = false;
            label.textContent = originalText;
        }
    });
});
