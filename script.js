'use strict';
(() => {
  const root = document.documentElement;
  const read = key => {
    try { return localStorage.getItem(key); } catch { return null; }
  };
  const store = (key, value) => {
    try { localStorage.setItem(key, value); } catch {}
  };
  let lang = read('cf-site-lang') === 'en' ? 'en' : 'ar';
  const savedTheme = read('theme');
  if (savedTheme === 'light' || savedTheme === 'dark') root.dataset.theme = savedTheme;
  const markLanguage = () => {
    root.lang = lang;
    root.dir = lang === 'ar' ? 'rtl' : 'ltr';
  };
  markLanguage();
  document.addEventListener('DOMContentLoaded', () => {
    const langButton = document.getElementById('lang-switch');
    const themeButton = document.getElementById('theme-switch');
    const tools = document.querySelector('.tools');
    const arabicTitle = document.title;
    const englishTitle = document.body.dataset.titleEn + ' · Shizu CoreFetch';
    const syncTheme = () => {
      const dark = root.dataset.theme
        ? root.dataset.theme === 'dark'
        : matchMedia('(prefers-color-scheme:dark)').matches;
      themeButton.setAttribute('aria-pressed', String(dark));
      return dark;
    };
    function applyLanguage() {
      markLanguage();
      document.querySelectorAll('[data-label-ar]').forEach(node => {
        const label = lang === 'ar' ? node.dataset.labelAr : node.dataset.labelEn;
        node.setAttribute('aria-label', label);
        if (node.hasAttribute('title')) node.title = label;
      });
      document.querySelectorAll('[data-alt-ar]').forEach(node => {
        node.alt = lang === 'ar' ? node.dataset.altAr : node.dataset.altEn;
      });
      langButton.lang = lang === 'ar' ? 'en' : 'ar';
      langButton.textContent = lang === 'ar' ? 'English' : 'العربية';
      document.title = lang === 'ar' ? arabicTitle : englishTitle;
    }
    applyLanguage();
    syncTheme();
    tools.hidden = false;
    langButton.addEventListener('click', () => {
      lang = lang === 'ar' ? 'en' : 'ar';
      store('cf-site-lang', lang);
      applyLanguage();
    });
    themeButton.addEventListener('click', () => {
      const next = syncTheme() ? 'light' : 'dark';
      root.dataset.theme = next;
      store('theme', next);
      syncTheme();
    });
    matchMedia('(prefers-color-scheme: dark)').addEventListener('change', syncTheme);
  });
})();
