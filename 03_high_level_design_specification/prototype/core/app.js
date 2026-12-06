/* ==========================================================================
   Prototype Router, Floating Glass Dock Shell, Accessibility & Event Engine
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  FC.Screens = FC.Screens || {};

  const SCREEN_META = [
    { id: 'Login', label: '登录', group: '冰箱库存与入库', uc: 'UC-01' },
    { id: 'Main', label: '冰箱首页', group: '冰箱库存与入库', uc: 'UC-04/06' },
    { id: 'AddItem', label: '手动入库', group: '冰箱库存与入库', uc: 'UC-04' },
    { id: 'PreEntry', label: '预录入复核', group: '冰箱库存与入库', uc: 'UC-05' },
    { id: 'Tonight', label: '今晚吃什么', group: '菜谱规划与采购清单', uc: 'UC-07' },
    { id: 'Recipe', label: '菜谱详情', group: '菜谱规划与采购清单', uc: 'UC-07/11a' },
    { id: 'AiChef', label: 'AI 配菜', group: '菜谱规划与采购清单', uc: 'UC-09' },
    { id: 'Shopping', label: '采购清单', group: '菜谱规划与采购清单', uc: 'UC-08' },
    { id: 'Discover', label: '发现', group: '发现、我的与月报', uc: 'UC-11a/11b' },
    { id: 'Me', label: '我的', group: '发现、我的与月报', uc: 'UC-02/06' },
    { id: 'Report', label: '月度报告', group: '发现、我的与月报', uc: 'UC-10' },
    { id: 'Preferences', label: '偏好设置', group: '设置与社区子页', uc: 'UC-02' },
    { id: 'Security', label: '账号安全', group: '设置与社区子页', uc: 'UC-01' },
    { id: 'Favorites', label: '收藏与AI历史', group: '设置与社区子页', uc: 'UC-09/11b' },
    { id: 'Publish', label: '发布菜谱', group: '设置与社区子页', uc: 'UC-11b' }
  ];

  const TABS = [
    { id: 'Main', label: '冰箱', icon: 'fridge', activeIcon: 'fridgeSolid' },
    { id: 'Tonight', label: '吃什么', icon: 'bowl', activeIcon: 'bowlSolid' },
    { id: 'Shopping', label: '清单', icon: 'checklist', activeIcon: 'checklistSolid' },
    { id: 'Discover', label: '发现', icon: 'compass', activeIcon: 'compassSolid' },
    { id: 'Me', label: '我的', icon: 'user', activeIcon: 'userSolid' }
  ];

  const TAB_IDS = new Set(TABS.map(function (t) { return t.id; }));
  const OVERLAY_TOPBAR_IDS = new Set(['Login', 'Recipe']);
  const FOCUSABLE = 'a[href],button:not([disabled]),input:not([disabled]),select:not([disabled]),textarea:not([disabled]),[tabindex]:not([tabindex="-1"])';

  function $(id) {
    return document.getElementById(id);
  }

  function keyOf(el) {
    if (!el) return '';
    return [
      el.tagName,
      el.getAttribute('data-focus-key') || '',
      el.getAttribute('aria-label') || '',
      el.getAttribute('name') || '',
      (el.textContent || '').trim().slice(0, 32)
    ].join('|');
  }

  function renderTopBar(isOverlay) {
    return (
      '<div class="wx-topbar' + (isOverlay ? ' is-overlay' : '') + '" aria-hidden="true">' +
        '<span class="wx-time tabular">09:00</span>' +
        '<div class="wx-right">' +
          '<div class="wx-signals">' +
            '<svg width="15" height="11" viewBox="0 0 15 11" fill="currentColor">' +
              '<rect x="0" y="7" width="2.4" height="4" rx="0.8"/>' +
              '<rect x="3.8" y="5" width="2.4" height="6" rx="0.8"/>' +
              '<rect x="7.6" y="3" width="2.4" height="8" rx="0.8"/>' +
              '<rect x="11.4" y="0.5" width="2.4" height="10.5" rx="0.8"/>' +
            '</svg>' +
            '<svg width="14" height="11" viewBox="0 0 16 12" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round">' +
              '<path d="M1.5 4.2a9.5 9.5 0 0 1 13 0"/><path d="M4.2 7a5.8 5.8 0 0 1 7.6 0"/><circle cx="8" cy="10" r="1.2" fill="currentColor" stroke="none"/>' +
            '</svg>' +
            '<svg width="22" height="11" viewBox="0 0 22 11" fill="none">' +
              '<rect x="0.7" y="1" width="18" height="9" rx="2.5" stroke="currentColor" stroke-width="1.2" opacity="0.85"/>' +
              '<rect x="2.2" y="2.5" width="14" height="6" rx="1.2" fill="currentColor"/>' +
              '<path d="M20 4v3" stroke="currentColor" stroke-width="1.4" stroke-linecap="round" opacity="0.6"/>' +
            '</svg>' +
          '</div>' +
          '<div class="wx-capsule">' +
            '<svg width="16" height="6" viewBox="0 0 16 6" fill="currentColor"><circle cx="2.5" cy="3" r="1.4"/><circle cx="8" cy="3" r="1.8"/><circle cx="13.5" cy="3" r="1.4"/></svg>' +
            '<span class="wx-capsule-sep"></span>' +
            '<svg width="14" height="14" viewBox="0 0 14 14" fill="none" stroke="currentColor" stroke-width="1.5"><circle cx="7" cy="7" r="5.5"/><circle cx="7" cy="7" r="2" fill="currentColor" stroke="none"/></svg>' +
          '</div>' +
        '</div>' +
      '</div>'
    );
  }

  function renderFloatingDock(activeId) {
    if (!TAB_IDS.has(activeId)) return '';
    return (
      '<div class="glass-dock-wrap">' +
        '<nav class="glass-dock" aria-label="主导航">' +
          TABS.map(function (t) {
            const on = t.id === activeId;
            return (
              '<a class="glass-tab" href="#' + t.id + '" data-go="' + t.id + '"' + (on ? ' aria-current="page"' : '') + '>' +
                FC.Icons.dualIcon(t.icon, t.activeIcon, on, { size: 20, stroke: 1.55 }) +
                '<span>' + t.label + '</span>' +
              '</a>'
            );
          }).join('') +
        '</nav>' +
      '</div>'
    );
  }

  const App = {
    cur: 'Login',
    theme: 'light',
    opener: null,
    lastLive: '',
    pending: false,
    handlers: {},

    init: function () {
      const qs = new URLSearchParams(global.location.search || '');
      if (qs.get('shot') === '1') {
        document.body.classList.add('shot');
      }
      if (qs.get('theme') === 'dark') {
        this.setTheme('dark');
      }
      this.renderStudioNav();
      this.bindGlobalEvents();
      const hash = (global.location.hash || '').replace('#', '');
      const initial = FC.Screens[hash] ? hash : 'Login';
      this.go(initial, false);
    },

    renderStudioNav: function () {
      const nav = $('studio-nav');
      if (!nav) return;
      let html = '';
      let lastGroup = '';
      SCREEN_META.forEach(function (s) {
        if (s.group !== lastGroup) {
          if (lastGroup) html += '</div>';
          html += '<div class="studio-group"><span class="studio-group-label">' + s.group + '</span>';
          lastGroup = s.group;
        }
        html += (
          '<button type="button" class="studio-nav-btn" data-go="' + s.id + '">' +
            '<span>' + s.label + '</span>' +
            '<span class="studio-nav-uc">' + s.uc + '</span>' +
          '</button>'
        );
      });
      if (lastGroup) html += '</div>';
      nav.innerHTML = html;
    },

    setTheme: function (theme) {
      this.theme = theme === 'dark' ? 'dark' : 'light';
      if (this.theme === 'dark') {
        document.documentElement.setAttribute('data-theme', 'dark');
      } else {
        document.documentElement.removeAttribute('data-theme');
      }
      const btn = $('theme-toggle-btn');
      if (btn) {
        btn.setAttribute('aria-pressed', this.theme === 'dark' ? 'true' : 'false');
        btn.innerHTML = (this.theme === 'dark'
          ? FC.Icons.icon('sun', { size: 16 }) + '<span>浅色模式</span>'
          : FC.Icons.icon('moon', { size: 16 }) + '<span>深色模式</span>');
      }
    },

    go: function (screenId, moveFocus) {
      if (!FC.Screens[screenId]) screenId = 'Main';
      this.cur = screenId;
      if (global.location.hash !== '#' + screenId) {
        try { global.history.replaceState(null, '', '#' + screenId); } catch (e) {}
      }
      const meta = SCREEN_META.find(function (m) { return m.id === screenId; });
      if (meta) {
        document.title = meta.label + ' · 鲜厨管家小程序原型';
      }
      document.querySelectorAll('.studio-nav-btn[data-go]').forEach(function (b) {
        if (b.dataset.go === screenId) b.setAttribute('aria-current', 'page');
        else b.removeAttribute('aria-current');
      });
      this.opener = null;
      this.render(true);
      if (moveFocus) {
        const h = $('phone-view').querySelector('h1');
        if (h) {
          h.setAttribute('tabindex', '-1');
          h.focus({ preventScroll: true });
        }
      }
    },

    schedule: function () {
      if (this.pending) return;
      this.pending = true;
      const self = this;
      requestAnimationFrame(function () {
        self.pending = false;
        self.render(false);
      });
    },

    render: function (fresh) {
      const screen = FC.Screens[this.cur];
      if (!screen) return;

      const phone = $('phone');
      const viewEl = $('phone-view');
      const hadDialog = !fresh && !!$('phone-overlay').querySelector('[role="dialog"]');
      const activeEl = document.activeElement;
      const prevFocus = !fresh && activeEl && (phone.contains(activeEl) || $('demo-box').contains(activeEl))
        ? { k: keyOf(activeEl), i: this.focusables().indexOf(activeEl) }
        : null;

      const scrollTops = fresh ? [] : Array.from(viewEl.querySelectorAll('.screen-scroll, .recipe-sheet-body, .sheet-scroll')).map(function (el) { return el.scrollTop; });

      const out = screen.render(FC.Store.getState(), FC.Store) || {};
      this.handlers = out.actions || {};

      $('phone-topbar').innerHTML = renderTopBar(OVERLAY_TOPBAR_IDS.has(this.cur));
      viewEl.innerHTML = out.view || '';
      $('phone-tabbar').innerHTML = renderFloatingDock(this.cur);

      const st = FC.Store.getState();
      $('phone-undo').innerHTML = st.ui.undoMsg && this.cur === 'Main'
        ? '<div class="undo-bar">' +
            '<span class="undo-msg" data-live>' + FC.esc(st.ui.undoMsg) + '</span>' +
            '<button type="button" class="undo-btn" data-action="undoFridge">撤销</button>' +
            '<button type="button" class="undo-close" aria-label="关闭撤销提示" data-action="dismissUndo">' + FC.Icons.icon('x', { size: 18 }) + '</button>' +
          '</div>'
        : '';

      $('phone-overlay').innerHTML = out.overlay || '';
      $('phone-toast').innerHTML = st.ui.toast
        ? '<div class="toast-pill" data-live>' + FC.esc(st.ui.toast) + '</div>'
        : '';

      const demoBox = $('demo-box');
      const demoList = $('demo-list');
      if (out.demos && out.demos.length) {
        demoList.innerHTML = out.demos.map(function (d) {
          return '<button type="button" class="studio-demo-btn" data-action="' + d.action + '">' + FC.esc(d.label) + '</button>';
        }).join('');
        demoBox.hidden = false;
      } else {
        demoList.innerHTML = '';
        demoBox.hidden = true;
      }

      if (!fresh) {
        Array.from(viewEl.querySelectorAll('.screen-scroll, .recipe-sheet-body, .sheet-scroll')).forEach(function (el, idx) {
          if (scrollTops[idx]) el.scrollTop = scrollTops[idx];
        });
      }

      this.applyRovingTabindex();

      const dlg = $('phone-overlay').querySelector('[role="dialog"]');
      const bgNodes = [$('phone-topbar'), $('phone-view'), $('phone-tabbar'), $('phone-undo')];
      bgNodes.forEach(function (n) {
        if (n) n.inert = !!dlg;
      });

      if (dlg && !hadDialog) {
        this.opener = prevFocus;
        const target = dlg.querySelector('[data-autofocus]') || dlg.querySelector(FOCUSABLE);
        if (target) target.focus({ preventScroll: true });
      } else if (!dlg && hadDialog) {
        this.restoreFocus(this.opener);
        this.opener = null;
      } else if (prevFocus && !phone.contains(document.activeElement) && !$('demo-box').contains(document.activeElement)) {
        this.restoreFocus(prevFocus);
      }

      this.announce(fresh);
    },

    patchFragment: function (targetName, html, actions) {
      const el = $('phone-view').querySelector('[data-live-target="' + targetName + '"]');
      if (!el) return;
      Object.assign(this.handlers, actions || {});
      el.innerHTML = html;
      this.announce(false);
    },

    focusables: function () {
      const p = Array.from($('phone').querySelectorAll(FOCUSABLE));
      const d = Array.from($('demo-box').querySelectorAll(FOCUSABLE));
      return p.concat(d);
    },

    restoreFocus: function (prev) {
      if (!prev) return;
      const list = this.focusables();
      const same = list.filter(function (el) { return keyOf(el) === prev.k; });
      const target = same.length
        ? same.reduce(function (a, b) { return Math.abs(list.indexOf(b) - prev.i) < Math.abs(list.indexOf(a) - prev.i) ? b : a; })
        : list[Math.min(prev.i, list.length - 1)];
      if (target) target.focus({ preventScroll: true });
    },

    applyRovingTabindex: function () {
      $('phone').querySelectorAll('[role="tablist"], [role="radiogroup"]').forEach(function (group) {
        const items = Array.from(group.querySelectorAll('[role="tab"], [role="radio"]'));
        if (!items.length) return;
        const active = items.find(function (el) {
          return el.getAttribute('aria-selected') === 'true' || el.getAttribute('aria-checked') === 'true';
        }) || items[0];
        items.forEach(function (el) {
          el.setAttribute('tabindex', el === active ? '0' : '-1');
        });
      });
    },

    announce: function (fresh) {
      const texts = Array.from($('phone').querySelectorAll('[data-live]'))
        .map(function (el) { return (el.textContent || '').trim(); })
        .filter(Boolean)
        .join('。');
      if (fresh || !texts || texts === this.lastLive) {
        if (fresh) this.lastLive = texts;
        return;
      }
      this.lastLive = texts;
      const region = $('sr-live');
      if (!region) return;
      region.textContent = '';
      setTimeout(function () { region.textContent = texts; }, 40);
    },

    bindGlobalEvents: function () {
      const self = this;

      document.addEventListener('click', function (e) {
        const goEl = e.target.closest('[data-go]');
        if (goEl) {
          if (goEl.tagName === 'A') e.preventDefault();
          self.go(goEl.dataset.go, true);
          return;
        }
        const actEl = e.target.closest('[data-action]');
        if (actEl) {
          const name = actEl.dataset.action;
          if (name === 'undoFridge') { FC.Store.undoFridge(); return; }
          if (name === 'dismissUndo') { FC.Store.dismissUndo(); return; }
          if (name === 'resetStore') { FC.Store.reset(); return; }
          if (name === 'toggleTheme') { self.setTheme(self.theme === 'dark' ? 'light' : 'dark'); return; }
          const fn = self.handlers[name];
          if (typeof fn === 'function') fn(actEl, e);
        }
      });

      document.addEventListener('change', function (e) {
        const chEl = e.target.closest('[data-change]');
        if (!chEl) return;
        const fn = self.handlers[chEl.dataset.change];
        if (typeof fn === 'function') fn(chEl, e);
      });

      document.addEventListener('input', function (e) {
        const inEl = e.target.closest('[data-input]');
        if (!inEl) return;
        const fn = self.handlers[inEl.dataset.input];
        if (typeof fn === 'function') fn(inEl, e);
      });

      document.addEventListener('submit', function (e) {
        const form = e.target.closest('form[data-submit]');
        if (!form) return;
        e.preventDefault();
        const fn = self.handlers[form.dataset.submit];
        if (typeof fn === 'function') fn(form, e);
      });

      document.addEventListener('keydown', function (e) {
        if (e.key === 'Escape') {
          const closeBtn = $('phone-overlay').querySelector('[data-close]') || $('phone').querySelector('[data-close]');
          if (closeBtn) {
            e.preventDefault();
            closeBtn.click();
          }
          return;
        }
        const group = e.target.closest && e.target.closest('[role="tablist"], [role="radiogroup"]');
        if (!group) return;
        const keys = ['ArrowLeft', 'ArrowRight', 'ArrowUp', 'ArrowDown', 'Home', 'End'];
        if (keys.indexOf(e.key) < 0) return;
        const items = Array.from(group.querySelectorAll('[role="tab"], [role="radio"]'));
        let idx = items.indexOf(e.target);
        if (idx < 0) return;
        if (e.key === 'Home') idx = 0;
        else if (e.key === 'End') idx = items.length - 1;
        else idx = (idx + (e.key === 'ArrowLeft' || e.key === 'ArrowUp' ? -1 : 1) + items.length) % items.length;
        e.preventDefault();
        items[idx].focus();
        items[idx].click();
      });

      global.addEventListener('hashchange', function () {
        const next = (global.location.hash || '').replace('#', '');
        if (next && next !== self.cur && FC.Screens[next]) {
          self.go(next, true);
        }
      });
    }
  };

  FC.App = App;
  global.addEventListener('DOMContentLoaded', function () {
    App.init();
  });
})(window);
