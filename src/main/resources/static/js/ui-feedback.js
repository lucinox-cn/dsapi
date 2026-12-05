(() => {
  const root = document.createElement('div');
  root.id = 'toast-root';
  document.addEventListener('DOMContentLoaded', () => document.body.appendChild(root));
  if (document.body) document.body.appendChild(root);

  function toast(message, type = 'info', durationMs = 3200) {
    const el = document.createElement('div');
    el.className = `toast ${type}`;
    el.innerHTML = `<div class="toast-msg"></div><button class="toast-close" type="button">×</button>`;
    el.querySelector('.toast-msg').textContent = message || '';
    root.appendChild(el);
    const close = () => {
      el.classList.add('hide');
      setTimeout(() => el.remove(), 280);
    };
    el.querySelector('.toast-close').onclick = close;
    if (durationMs > 0) setTimeout(close, durationMs);
    return el;
  }

  async function withButtonLoading(btn, fn, loadingText) {
    if (!btn) return fn();
    if (btn.dataset.loading === '1') return;
    const old = btn.textContent;
    btn.dataset.loading = '1';
    btn.classList.add('is-loading');
    btn.disabled = true;
    if (loadingText) {
      btn.setAttribute('data-old-text', old);
      btn.textContent = loadingText;
    }
    try {
      return await fn();
    } finally {
      btn.dataset.loading = '0';
      btn.classList.remove('is-loading');
      btn.disabled = false;
      if (loadingText) btn.textContent = old;
    }
  }

  function bindRipple(scope = document) {
    scope.querySelectorAll('button, .tab').forEach((btn) => {
      if (btn.dataset.rippleBound) return;
      btn.dataset.rippleBound = '1';
      btn.addEventListener('click', (e) => {
        const rect = btn.getBoundingClientRect();
        const ink = document.createElement('span');
        ink.className = 'ripple-ink';
        const size = Math.max(rect.width, rect.height);
        ink.style.width = ink.style.height = size + 'px';
        ink.style.left = (e.clientX - rect.left - size / 2) + 'px';
        ink.style.top = (e.clientY - rect.top - size / 2) + 'px';
        btn.appendChild(ink);
        setTimeout(() => ink.remove(), 560);
      });
    });
  }

  function setFieldError(input, message) {
    if (!input) return;
    const wrap = input.parentElement || input;
    let tip = wrap.querySelector('.field-error');
    if (!message) {
      if (tip) tip.remove();
      return;
    }
    if (!tip) {
      tip = document.createElement('div');
      tip.className = 'field-error';
      wrap.appendChild(tip);
    }
    tip.textContent = message;
  }

  window.UiFeedback = { toast, withButtonLoading, bindRipple, setFieldError };
})();
