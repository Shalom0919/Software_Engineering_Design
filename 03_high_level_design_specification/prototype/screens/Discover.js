/* ==========================================================================
   mp09_discover — 无框美食摄影画廊、搜索与保鲜常识 (UC-11a, UC-11b)
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const A = FC.Artwork;
  const esc = FC.esc;

  function buildResultsHtml(st) {
    const curCat = st.discover.cat;
    const q = (st.discover.query || '').trim().toLowerCase();
    const list = st.recipes.filter(function (r) {
      const catOk = curCat === '全部' || r.tags.indexOf(curCat) > -1;
      if (!catOk) return false;
      if (!q) return true;
      const inTitle = r.name.toLowerCase().indexOf(q) > -1;
      const inIngs = r.ingredients.some(function (g) { return g.name.toLowerCase().indexOf(q) > -1; });
      return inTitle || inIngs;
    });

    if (!list.length) {
      return (
        '<div class="surface-inset card-pad" style="text-align:center;display:flex;flex-direction:column;align-items:center;gap:10px;padding:24px 16px">' +
          '<p data-live style="font-size:var(--text-ui);font-weight:600">未找到“' + esc(st.discover.query || curCat) + '”相关菜谱</p>' +
          '<p style="font-size:var(--text-caption);color:var(--text-secondary)">试试更换食材关键词，或查看全部公开菜谱。</p>' +
          '<button type="button" class="btn btn-outline btn-sm btn-pill" data-action="resetSearch">清空筛选条件</button>' +
        '</div>'
      );
    }

    return (
      '<div class="discover-grid">' +
        list.map(function (r) {
          return (
            '<a href="#Recipe" class="discover-card" data-action="open-' + r.id + '">' +
              '<div class="photo-frame discover-photo">' +
                A.dishArt(r.art, r.name) +
                '<span class="photo-time-chip tabular">' + r.time + '&nbsp;分钟</span>' +
              '</div>' +
              '<div style="padding-inline:2px">' +
                '<p style="font-size:var(--text-body);font-weight:600;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">' + esc(r.name) + '</p>' +
                '<p style="font-size:var(--text-micro);color:var(--text-secondary)">' + (r.source === 'OFFICIAL' ? '官方菜谱' : '用户投稿') + '</p>' +
              '</div>' +
            '</a>'
          );
        }).join('') +
      '</div>'
    );
  }

  FC.Screens.Discover = {
    render: function (st, Store) {
      const curCat = st.discover.cat;
      const cats = ['全部', '快手菜', '家常菜', '下饭菜', '素菜', '汤羹'];

      const catPills = cats.map(function (c) {
        const on = c === curCat;
        return '<button type="button" class="pill" aria-pressed="' + (on ? 'true' : 'false') + '" data-action="cat-' + c + '">' + c + '</button>';
      }).join('');

      const tipsHtml = st.freshnessTips.map(function (t) {
        return (
          '<article class="tip-peek-card">' +
            '<h3 style="font-size:var(--text-ui);font-weight:600">' + esc(t.name) + '</h3>' +
            '<p style="font-size:var(--text-micro);line-height:1.55;color:var(--text-secondary)">' + esc(t.tip) + '</p>' +
          '</article>'
        );
      }).join('');

      const view =
        '<header class="screen-header">' +
          '<div>' +
            '<h1 class="screen-title">发现</h1>' +
            '<p class="screen-sub">公开菜谱广场与保鲜常识</p>' +
          '</div>' +
          '<button type="button" class="header-pill-link" data-action="openPublish">' +
            I.icon('plus', { size: 15, stroke: 2.2 }) +
            '<span>投稿</span>' +
          '</button>' +
        '</header>' +

        '<main class="screen-scroll has-dock" id="main">' +
          '<label class="search-pill">' +
            '<span style="color:var(--text-tertiary);display:grid;place-items:center">' + I.icon('search', { size: 17, stroke: 1.9 }) + '</span>' +
            '<span class="sr-only">搜索菜谱名或食材</span>' +
            '<input id="discover-search" class="search-input" type="search" placeholder="搜菜名或食材，如：豆腐" value="' + esc(st.discover.query) + '" data-input="searchInput">' +
            (st.discover.query ? '<button type="button" class="icon-btn" style="width:36px;height:36px" aria-label="清空搜索" data-action="clearQuery">' + I.icon('x', { size: 16, stroke: 2 }) + '</button>' : '') +
          '</label>' +

          '<div class="peeking-scroller" role="group" aria-label="按菜谱标签筛选">' + catPills + '</div>' +

          '<section aria-label="菜谱列表" data-live-target="discover-results">' +
            buildResultsHtml(st) +
          '</section>' +

          '<section class="section-stack" aria-label="保鲜常识">' +
            '<div class="section-heading-row"><h2 class="section-heading">保鲜常识</h2></div>' +
            '<div class="peeking-scroller">' + tipsHtml + '</div>' +
          '</section>' +
        '</main>';

      let overlay = '';
      if (st.discover.publishOpen) {
        overlay =
          '<div class="overlay-backdrop">' +
            '<button type="button" class="overlay-dismiss" data-close aria-label="关闭投稿窗口" data-action="closePublish"></button>' +
            '<form class="sheet-panel" role="dialog" aria-modal="true" aria-labelledby="pub-title" data-submit="submitPublish">' +
              '<div class="sheet-grabber" aria-hidden="true"></div>' +
              '<div style="display:flex;align-items:center;justify-content:space-between">' +
                '<h2 id="pub-title" style="font-size:1.125rem;font-weight:700">投稿新菜谱</h2>' +
                '<button type="button" class="icon-btn" aria-label="关闭" data-close data-action="closePublish">' + I.icon('x', { size: 18, stroke: 2 }) + '</button>' +
              '</div>' +
              '<div class="form-field">' +
                '<label class="form-label" for="pub-name">菜谱名称</label>' +
                '<input id="pub-name" name="title" class="text-input" type="text" placeholder="如：冬瓜排骨汤" data-autofocus required>' +
              '</div>' +
              '<div class="form-field">' +
                '<label class="form-label" for="pub-time">预计烹饪时长（分钟）</label>' +
                '<input id="pub-time" name="time" class="text-input tabular" type="text" inputmode="numeric" value="20">' +
              '</div>' +
              '<p style="font-size:var(--text-micro);color:var(--text-secondary)">提交后进入待审核队列，内容管理员审核通过后公开。</p>' +
              '<button type="submit" class="btn btn-lg btn-primary btn-pill" style="width:100%">提交审核</button>' +
            '</form>' +
          '</div>';
      }

      const actions = {
        openPublish: function () { st.discover.publishOpen = true; FC.App.render(false); },
        closePublish: function () { st.discover.publishOpen = false; FC.App.render(false); },
        clearQuery: function () { st.discover.query = ''; FC.App.render(false); },
        resetSearch: function () { st.discover.query = ''; st.discover.cat = '全部'; FC.App.render(false); },
        searchInput: function (el) {
          st.discover.query = el.value;
          const openActions = {};
          st.recipes.forEach(function (r) {
            openActions['open-' + r.id] = function (a, e) { e.preventDefault(); Store.openRecipe(r.id); };
          });
          openActions.resetSearch = actions.resetSearch;
          FC.App.patchFragment('discover-results', buildResultsHtml(st), openActions);
        },
        submitPublish: function (form) {
          const title = form.querySelector('[name="title"]').value;
          const time = form.querySelector('[name="time"]').value;
          Store.publishRecipe(title, time, '家常菜');
        }
      };

      cats.forEach(function (c) {
        actions['cat-' + c] = function () { st.discover.cat = c; FC.App.render(false); };
      });
      st.recipes.forEach(function (r) {
        actions['open-' + r.id] = function (el, e) { e.preventDefault(); Store.openRecipe(r.id); };
      });

      return { view: view, overlay: overlay, actions: actions };
    }
  };
})(window);
