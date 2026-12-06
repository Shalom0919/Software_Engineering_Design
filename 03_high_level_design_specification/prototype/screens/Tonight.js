/* ==========================================================================
   mp05_tonight — 今晚吃什么（横滑选材 + 沉浸式头图匹配 UC-07）
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const A = FC.Artwork;
  const esc = FC.esc;

  FC.Screens.Tonight = {
    render: function (st, Store) {
      const invNames = {};
      const invStatus = {};
      st.inventory.forEach(function (i) {
        if (i.status === 'OVERDUE') return;
        invNames[i.name] = true;
        if (!invStatus[i.name] || i.status === 'URGENT') invStatus[i.name] = i.status;
      });

      const chipPool = ['巴氏鲜奶', '西兰花', '鸡蛋', '冻虾仁', '嫩豆腐', '五花肉'].filter(function (n) { return invNames[n]; });
      const picked = st.tonight.picked;

      const chipsHtml = chipPool.map(function (name) {
        const on = picked.indexOf(name) > -1;
        const stCode = invStatus[name];
        const dis = !on && picked.length >= 3;
        const dotColor = stCode === 'URGENT' ? 'var(--urgent-dot)' : (stCode === 'NEAR' ? 'var(--near-dot)' : 'var(--fresh-dot)');
        return (
          '<button type="button" class="pill" aria-pressed="' + (on ? 'true' : 'false') + '" aria-disabled="' + (dis ? 'true' : 'false') + '" data-action="chip-' + name + '">' +
            (on ? '' : '<span class="badge-dot" style="background:' + dotColor + '" aria-hidden="true"></span>') +
            '<span>' + esc(name) + '</span>' +
          '</button>'
        );
      }).join('');

      const available = st.recipes.filter(function (r) {
        return !r.ingredients.some(function (ing) { return st.user.allergies.indexOf(ing.name) > -1; });
      }).map(function (r) {
        const mains = r.ingredients.filter(function (g) { return g.main; });
        const have = mains.filter(function (g) { return invNames[g.name]; });
        const miss = mains.filter(function (g) { return !invNames[g.name]; });
        const usesUrgent = have.some(function (g) { return invStatus[g.name] === 'URGENT'; });
        const ratio = mains.length ? have.length / mains.length : 0;
        return {
          recipe: r,
          haveNames: have.map(function (g) { return g.name; }),
          missNames: miss.map(function (g) { return g.name; }),
          mainTotal: mains.length,
          usesUrgent: usesUrgent,
          score: ratio * (usesUrgent ? 1.5 : 1)
        };
      });

      const strict = available.filter(function (x) {
        return picked.every(function (p) { return x.haveNames.indexOf(p) > -1; });
      }).filter(function (x) { return x.haveNames.length > 0; });

      const relaxed = picked.length > 0 && strict.length === 0;
      const pool = (relaxed
        ? available.filter(function (x) {
            return picked.some(function (p) { return x.haveNames.indexOf(p) > -1; }) && x.missNames.length <= 2;
          })
        : strict
      ).sort(function (a, b) { return b.score - a.score; });

      const heroMatch = pool[0];
      const restMatches = pool.slice(1);

      const heroHtml = heroMatch
        ? '<a href="#Recipe" class="recipe-hero-card" data-action="open-' + heroMatch.recipe.id + '">' +
            '<div class="photo-frame recipe-hero-photo">' +
              A.dishArt(heroMatch.recipe.art, heroMatch.recipe.name) +
              '<span class="photo-time-chip tabular">' + heroMatch.recipe.time + '&nbsp;分钟</span>' +
            '</div>' +
            '<div style="padding:12px 14px 14px;display:flex;flex-direction:column;gap:6px">' +
              '<div style="display:flex;align-items:center;justify-content:space-between;gap:8px">' +
                '<span style="font-size:1.125rem;font-weight:700">' + esc(heroMatch.recipe.name) + '</span>' +
                '<div style="display:flex;gap:5px">' +
                  (heroMatch.usesUrgent ? '<span class="badge badge-urgent"><span class="badge-dot" aria-hidden="true"></span>消耗临期</span>' : '') +
                  '<span class="badge badge-fresh tabular">已有&nbsp;' + heroMatch.haveNames.length + '/' + heroMatch.mainTotal + '</span>' +
                '</div>' +
              '</div>' +
              '<p style="font-size:var(--text-caption);color:var(--text-secondary)">' +
                '用到：' + esc(heroMatch.haveNames.join('、')) +
                (heroMatch.missNames.length ? ' · 缺&nbsp;' + esc(heroMatch.missNames.join('、')) : ' · 食材齐全') +
              '</p>' +
            '</div>' +
          '</a>'
        : '';

      const restHtml = restMatches.map(function (x) {
        const r = x.recipe;
        return (
          '<a href="#Recipe" class="recipe-row-card" data-action="open-' + r.id + '">' +
            '<div class="photo-frame recipe-row-thumb">' + A.dishArt(r.art, r.name) + '</div>' +
            '<div style="flex:1;min-width:0;display:flex;flex-direction:column;gap:4px">' +
              '<div style="display:flex;align-items:baseline;justify-content:space-between;gap:8px">' +
                '<span style="font-size:var(--text-heading);font-weight:600;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">' + esc(r.name) + '</span>' +
                '<span class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">' + r.time + '&nbsp;分钟</span>' +
              '</div>' +
              '<div style="display:flex;gap:5px">' +
                (x.usesUrgent ? '<span class="badge badge-urgent"><span class="badge-dot" aria-hidden="true"></span>消耗临期</span>' : '') +
                '<span class="badge badge-fresh tabular">已有&nbsp;' + x.haveNames.length + '/' + x.mainTotal + '</span>' +
              '</div>' +
              '<p style="font-size:var(--text-micro);color:var(--text-secondary);overflow:hidden;text-overflow:ellipsis;white-space:nowrap">' +
                '用到：' + esc(x.haveNames.join('、')) + (x.missNames.length ? ' · 缺&nbsp;' + esc(x.missNames.join('、')) : '') +
              '</p>' +
            '</div>' +
          '</a>'
        );
      }).join('');

      const emptyHtml = pool.length === 0
        ? '<div class="surface-inset card-pad" style="text-align:center;display:flex;flex-direction:column;align-items:center;gap:10px;padding:24px 16px">' +
            '<p data-live style="font-size:var(--text-ui);font-weight:600">暂未匹配到同时包含所选食材的菜谱</p>' +
            '<p style="font-size:var(--text-caption);color:var(--text-secondary)">放宽至只缺 1–2 样主料后仍无命中，建议减少选中食材或试试 AI 配菜。</p>' +
            '<button type="button" class="btn btn-outline btn-sm btn-pill" data-action="clearChips">清空所选食材</button>' +
          '</div>'
        : '';

      const view =
        '<header class="screen-header">' +
          '<div>' +
            '<h1 class="screen-title">今晚吃什么</h1>' +
            '<p class="screen-sub">已滤忌口：' + esc(st.user.allergies.join('、') || '无') + ' · 优先消耗临期</p>' +
          '</div>' +
          (picked.length ? '<button type="button" class="header-text-btn" data-action="clearChips">清空(' + picked.length + ')</button>' : '') +
        '</header>' +

        '<main class="screen-scroll has-dock" id="main">' +
          '<section class="section-stack" style="gap:8px" aria-label="指定优先消耗食材">' +
            '<div class="peeking-scroller" role="group" aria-label="点选最多 3 样优先用掉的食材">' + chipsHtml + '</div>' +
            (picked.length >= 3 ? '<p data-live style="font-size:var(--text-micro);color:var(--near-fg);font-weight:500">已选满 3 样优先食材</p>' : '') +
          '</section>' +

          '<a href="#AiChef" data-go="AiChef" class="ai-obsidian-bar">' +
            I.icon('sparkle', { size: 20, stroke: 1.9 }) +
            '<div style="flex:1;min-width:0">' +
              '<span style="font-size:var(--text-ui);font-weight:600">AI 创意配菜</span>' +
              '<span style="font-size:var(--text-micro);opacity:0.78;margin-inline-start:8px" class="tabular">今日余 ' + st.user.aiQuota + '/' + st.user.aiLimit + ' 次</span>' +
            '</div>' +
            I.icon('chevronRight', { size: 17, stroke: 2 }) +
          '</a>' +

          (relaxed && pool.length > 0
            ? '<div class="callout callout-near" data-live>' +
                I.icon('info', { size: 17, stroke: 2 }) +
                '<p class="callout-body">已放宽至只缺 1–2 样主料的菜谱结果。</p>' +
              '</div>'
            : '') +

          '<section class="section-stack" style="gap:12px" aria-label="匹配菜谱">' +
            '<div class="section-heading-row"><h2 class="section-heading tabular">' + (relaxed ? '放宽匹配' : '优先推荐') + ' · ' + pool.length + '&nbsp;道</h2></div>' +
            heroHtml +
            restHtml +
            emptyHtml +
          '</section>' +
        '</main>';

      const actions = {
        clearChips: function () { Store.clearTonightChips(); }
      };
      chipPool.forEach(function (name) {
        actions['chip-' + name] = function () {
          if (picked.indexOf(name) === -1 && picked.length >= 3) return;
          Store.toggleTonightChip(name);
        };
      });
      st.recipes.forEach(function (r) {
        actions['open-' + r.id] = function (el, e) { e.preventDefault(); Store.openRecipe(r.id); };
      });

      return { view: view, actions: actions };
    }
  };
})(window);
