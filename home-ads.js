'use strict';
(() => {
  // Enable only AFTER adding the exact homepage subdomain to the Auto Ads
  // page exclusions in AdSense. This must never change parent-domain settings.
  const autoAdsExcluded = true;
  // AdSense page-exclusion changes can take up to one hour to propagate.
  const activateAfter = Date.parse('2027-01-01T15:17:00Z');
  // Responsive display ad-unit IDs issued by the existing publisher account.
  // Empty IDs deliberately make no ad requests.
  const slots = Object.freeze({
    gallery: '5428029294',
    scanner: '2007659033',
    community: '7720606988',
    developer: '3046864807'
  });
  const publisher = 'ca-pub-8266760443476569';
  if (!autoAdsExcluded || Date.now() < activateAfter ||
      location.protocol !== 'https:' ||
      location.hostname !== 'shizucorefetch.siwane.xyz' ||
      !['/', '/index.html'].includes(location.pathname)) return;

  const candidates = [];
  const used = new Set();
  const pageWidth = document.getElementById('main')?.clientWidth || 0;
  if (pageWidth < 306) return; // narrow pages cannot reliably fit a 280px unit
  const minDistance = Math.max(320, Math.min(480, innerHeight * .38));
  let previous = -Infinity;
  for (const [section, id] of Object.entries(slots)) {
    const anchor = document.getElementById(section);
    if (!anchor || !/^\d{10}$/.test(id) || used.has(id)) continue;
    const bottom = anchor.getBoundingClientRect().bottom + scrollY;
    if (bottom - previous < minDistance) continue; // avoid dense consecutive ads
    candidates.push({anchor,id,section}); used.add(id); previous = bottom;
  }
  if (!candidates.length) return;

  // The standard AdSense loader is fetched exactly once, from the existing
  // publisher. Until the script loads no ad wrappers or empty space are added.
  const loader = document.createElement('script');
  loader.async = true;
  loader.crossOrigin = 'anonymous';
  loader.src = 'https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js?client=' + publisher;
  loader.addEventListener('load', () => {
    for (const {anchor,id,section} of candidates) {
      const wrapper = document.createElement('aside');
      wrapper.className = 'home-ad';
      wrapper.dataset.adPlacement = section;
      const label = document.createElement('p');
      label.className = 'home-ad-label';
      label.id = 'ad-label-' + section;
      for (const [language,text] of [['ar','إعلانات'],['en','Advertisements']]) {
        const span = document.createElement('span');
        span.lang = language;
        span.dataset.lang = language;
        span.textContent = text;
        label.append(span);
      }
      wrapper.setAttribute('aria-labelledby', label.id);
      const ad = document.createElement('ins');
      ad.className = 'adsbygoogle';
      ad.dataset.adClient = publisher;
      ad.dataset.adSlot = id;
      // Official responsive parameters constrain the ad to the content card.
      ad.dataset.adFormat = 'horizontal';
      ad.dataset.fullWidthResponsive = 'false';
      wrapper.append(label,ad);

      // Google documents data-ad-status for collapsing genuinely unfilled
      // units. Never hide, move or manipulate a filled creative.
      const observer = new MutationObserver(() => {
        if (ad.getAttribute('data-ad-status') === 'unfilled') {
          wrapper.hidden = true;
          observer.disconnect();
        }
      });
      observer.observe(ad,{attributes:true,attributeFilter:['data-ad-status']});
      anchor.after(wrapper);
      try {
        (window.adsbygoogle = window.adsbygoogle || []).push({});
      } catch {
        observer.disconnect();
        wrapper.remove();
      }
    }
  },{once:true});
  document.head.append(loader);
})();
