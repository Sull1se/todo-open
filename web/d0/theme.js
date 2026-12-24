// 在首个样式表之前以带 nonce 的内联脚本执行。存储失败时仍可选择本页主题。
(() => {
  const key = 'design0.theme';
  const root = document.documentElement;
  function apply(value) {
    if (['light', 'dark', 'oled'].includes(value)) root.dataset.theme = value;
    else root.removeAttribute('data-theme');
  }
  function restore() {
    try { apply(localStorage.getItem(key)); } catch { apply(null); }
  }
  restore();
  window.addEventListener('storage', event => {
    if (event.key === key || event.key == null) restore();
  });
  window.design0Theme = {
    get() { return root.dataset.theme || 'system'; },
    set(value) {
      apply(value);
      try {
        if (root.hasAttribute('data-theme')) localStorage.setItem(key, value);
        else localStorage.removeItem(key);
      } catch { /* 本页选择保持有效。 */ }
    },
  };
})();
