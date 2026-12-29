/* Shared theme state. No network or account is needed. */
(() => {
  const root = document.documentElement;
  const read = () => { try { return localStorage.getItem('theme'); } catch { return null; } };
  const set = value => { root.dataset.theme = value; try { localStorage.setItem('theme',value); } catch {} };
  const saved = read();
  root.dataset.theme = saved === 'light' ? 'light' : 'dark';
  document.addEventListener('DOMContentLoaded', () => {
    // Responsive header heights keep the sticky section bar and anchor targets visible.
    const header = document.querySelector('.cf-header');
    const sections = document.querySelector('.docs-nav');
    const measure = () => {
      if (header) root.style.setProperty('--site-header-height', Math.ceil(header.getBoundingClientRect().height) + 'px');
      if (sections) root.style.setProperty('--docs-nav-height', Math.ceil(sections.getBoundingClientRect().height) + 'px');
    };
    measure();
    if (typeof ResizeObserver === 'function') {
      const observer = new ResizeObserver(measure);
      if(header) observer.observe(header);
      if(sections) observer.observe(sections);
    } else window.addEventListener('resize', measure);
    const button = document.getElementById('theme-switch');
    if (!button) return;
    const refresh = () => button.setAttribute('aria-pressed', String(root.dataset.theme === 'dark'));
    refresh();
    button.hidden = false;
    button.addEventListener('click', () => { set(root.dataset.theme === 'dark' ? 'light' : 'dark'); refresh(); });
    window.addEventListener('storage', event => {
      if(event.key === 'theme') { root.dataset.theme = event.newValue === 'light' ? 'light' : 'dark'; refresh(); }
    });
  });
})();
