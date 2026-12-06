/* ==========================================================================
   Offline Culinary Photography & Minimalist Category Squircle Icons
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});

  const PHOTO_FALLBACK_KEY = {
    creamy_shrimp: 'broccoli_shrimp',
    egg_pancake: 'tomato_egg',
    shrimp_custard: 'milk_egg'
  };

  function dishArt(key, altText) {
    const photos = FC.Photos || {};
    const resolved = photos[key] ? key : (PHOTO_FALLBACK_KEY[key] || 'broccoli_shrimp');
    const src = photos[resolved];
    const alt = FC.esc ? FC.esc(altText || '') : (altText || '');
    if (src) {
      return '<img src="' + src + '" alt="' + alt + '" decoding="async">';
    }
    return '<div style="width:100%;height:100%;background:var(--bg-surface)"></div>';
  }

  function loginHeroPhoto() {
    const photos = FC.Photos || {};
    if (photos.login_hero) {
      return '<img src="' + photos.login_hero + '" alt="" decoding="async">';
    }
    return '<div style="width:100%;height:100%;background:var(--bg-surface)"></div>';
  }

  function brandLogo(size) {
    const s = size || 44;
    return (
      '<svg width="' + s + '" height="' + s + '" viewBox="0 0 44 44" fill="none" aria-hidden="true">' +
      '<rect width="44" height="44" rx="13" fill="var(--cta-bg)"/>' +
      '<rect x="13" y="9.5" width="18" height="25" rx="4" stroke="var(--cta-fg)" stroke-width="1.9"/>' +
      '<path d="M13 19.5h18" stroke="var(--cta-fg)" stroke-width="1.8"/>' +
      '<path d="M17 13.5v2.6M17 23.2v4.5" stroke="var(--cta-fg)" stroke-width="1.9" stroke-linecap="round"/>' +
      '<circle cx="26.5" cy="14.8" r="2" fill="var(--accent)"/>' +
      '</svg>'
    );
  }

  const CAT_STYLES = {
    EGG_DAIRY: { bg: 'var(--near-bg)', fg: 'var(--near-fg)', path: '<path d="M12 4.5c3.5 0 5.5 4.8 5.5 8.5a5.5 5.5 0 0 1-11 0c0-3.7 2-8.5 5.5-8.5Z"/>' },
    VEGETABLE: { bg: 'var(--fresh-bg)', fg: 'var(--fresh-fg)', path: '<path d="M6 18c8 0 12-5 12-12-7 0-12 4-12 12Z"/><path d="M6 18l6-6"/>' },
    SEAFOOD: { bg: 'var(--ice-bg)', fg: 'var(--ice-fg)', path: '<path d="M4 12c3.5-4.5 9.5-4.5 13 0-3.5 4.5-9.5 4.5-13 0Z"/><path d="M17 12l3-3v6l-3-3Z"/>' },
    SOY: { bg: 'var(--ambient-bg)', fg: 'var(--ambient-fg)', path: '<rect x="6" y="6" width="12" height="12" rx="2.5"/><path d="M12 6v12M6 12h12"/>' },
    MEAT: { bg: 'var(--urgent-bg)', fg: 'var(--urgent-fg)', path: '<path d="M6 14c0-4.5 3.5-8 8-8a4 4 0 0 1 4 4c0 4.5-3.5 8-8 8a4 4 0 0 1-4-4Z"/><circle cx="13" cy="11" r="1.5"/>' },
    STAPLE: { bg: 'var(--ambient-bg)', fg: 'var(--ambient-fg)', path: '<path d="M5 13h14a7 7 0 0 1-14 0Z"/><path d="M8 10c1-2.5 2-3.5 4-4.5M12 10c1-2.5 2-3.5 4-4.5"/>' },
    SEASONING: { bg: 'var(--overdue-bg)', fg: 'var(--overdue-fg)', path: '<path d="M9 4.5h6v3l2 3.5V19H7v-8l2-3.5v-3Z"/><path d="M9 12h6"/>' },
    FRUIT: { bg: 'var(--urgent-bg)', fg: 'var(--urgent-fg)', path: '<circle cx="12" cy="13" r="6"/><path d="M12 7c0-2 1.5-3 3-3"/>' },
    HOUSEHOLD: { bg: 'var(--overdue-bg)', fg: 'var(--overdue-fg)', path: '<rect x="7" y="5" width="10" height="14" rx="2"/><path d="M7 9.5h10"/>' }
  };

  function categoryIcon(cat) {
    const c = CAT_STYLES[cat] || CAT_STYLES.VEGETABLE;
    return (
      '<span class="cat-squircle" style="background:' + c.bg + ';color:' + c.fg + '">' +
      '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + c.path + '</svg>' +
      '</span>'
    );
  }

  FC.Artwork = {
    brandLogo: brandLogo,
    dishArt: dishArt,
    loginHeroPhoto: loginHeroPhoto,
    categoryIcon: categoryIcon
  };
})(window);
