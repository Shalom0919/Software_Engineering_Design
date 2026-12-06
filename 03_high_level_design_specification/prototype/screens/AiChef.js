/* ==========================================================================
   mp07_ai_chef — 实拍食物头图 AI 创意配菜、降级与方案留存 (UC-09, U4, U14)
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const A = FC.Artwork;
  const esc = FC.esc;

  FC.Screens.AiChef = {
    render: function (st, Store) {
      const ai = st.aiChef;
      const batch = ai.batches[ai.batchIndex];
      const noQuota = st.user.aiQuota <= 0;

      const dishesHtml = batch.map(function (d) {
        const fav = Store.isFavorited('AI_DISH:' + d.id);
        const missText = d.miss.length
          ? d.miss.map(function (m) { return m.name + ' ' + m.qty + '\u00A0' + m.unit; }).join('、')
          : '无（冰箱食材齐全）';
        return (
          '<article class="ai-photo-card">' +
            '<div class="ai-photo-top photo-frame">' +
              A.dishArt(d.art, d.name) +
              '<span class="photo-time-chip tabular" style="inset-inline-start:10px;inset-inline-end:auto">' + d.time + '&nbsp;分钟 · 优先消耗临期</span>' +
              '<button type="button" class="glass-circle-btn" style="position:absolute;top:10px;inset-inline-end:10px;width:36px;height:36px;color:' + (fav ? 'var(--heart-active)' : 'currentColor') + '" aria-label="' + (fav ? '取消收藏 AI 菜品' : '收藏 AI 菜品') + '" aria-pressed="' + (fav ? 'true' : 'false') + '" data-action="fav-' + d.id + '">' +
                I.dualIcon('heart', 'heartSolid', fav, { size: 18, stroke: 1.9 }) +
              '</button>' +
            '</div>' +
            '<div style="padding:12px 14px 14px;display:flex;flex-direction:column;gap:8px">' +
              '<h2 style="font-size:1.0625rem;font-weight:700">' + esc(d.name) + '</h2>' +
              '<p style="font-size:var(--text-caption);color:var(--text-secondary);line-height:1.6">' + esc(d.steps) + '</p>' +
              '<p style="font-size:var(--text-micro);color:' + (d.miss.length ? 'var(--near-fg)' : 'var(--fresh-fg)') + ';font-weight:600">缺料：' + esc(missText) + '</p>' +
              '<div style="display:flex;gap:8px;margin-top:2px">' +
                '<button type="button" class="btn btn-secondary btn-sm btn-pill" style="flex:1" data-action="miss-' + d.id + '">缺料加入清单</button>' +
                '<button type="button" class="btn btn-outline btn-sm btn-pill" style="flex:1" data-action="deduct-' + d.id + '">按此扣减库存</button>' +
              '</div>' +
            '</div>' +
          '</article>'
        );
      }).join('');

      const view =
        '<header class="sub-header">' +
          '<a href="#Tonight" data-go="Tonight" class="icon-btn" aria-label="返回今晚吃什么">' + I.icon('chevronLeft', { size: 22, stroke: 2 }) + '</a>' +
          '<h1 class="sub-header-title">AI 创意配菜</h1>' +
          '<button type="button" class="header-text-btn" data-action="openHistory">历史记录</button>' +
        '</header>' +
        '<main class="screen-scroll" id="main">' +
          '<section class="surface-inset card-pad section-stack" style="gap:4px" aria-label="配菜输入与脱敏说明">' +
            '<p style="font-size:var(--text-caption);color:var(--text-primary)">' +
              '<strong style="font-weight:600">巴氏鲜奶、西兰花</strong>（临期）+ 鸡蛋、冻虾仁 · ' +
              '<span class="tabular">' + st.user.people + '&nbsp;人</span> · 忌口' + esc(st.user.allergies.join('、') || '无') +
            '</p>' +
            '<p class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">' +
              '仅发送食材名与人数，不发送账号信息 · 今日余 <strong style="color:var(--accent-text)">' + st.user.aiQuota + '/' + st.user.aiLimit + '</strong>&nbsp;次' +
            '</p>' +
          '</section>' +

          (ai.degraded
            ? '<a href="#Tonight" data-go="Tonight" class="callout callout-near" data-live style="text-decoration:none">' +
                I.icon('alert', { size: 18, stroke: 2 }) +
                '<div class="callout-body">' +
                  '<p class="callout-title">智能配菜响应超时（&gt;&nbsp;8&nbsp;s）</p>' +
                  '<p>已自动切换为本地菜谱匹配，本次已退还额度。<strong style="font-weight:600">查看本地匹配 ›</strong></p>' +
                '</div>' +
              '</a>'
            : '<div class="section-stack" style="gap:14px">' +
                '<p style="font-size:var(--text-micro);color:var(--fresh-fg);display:flex;align-items:center;gap:5px;font-weight:500">' +
                  I.icon('check', { size: 14, stroke: 2.2 }) +
                  '<span>方案已自动留存至“AI 配菜历史”，删除历史不影响已收藏菜品</span>' +
                '</p>' +
                dishesHtml +
                '<section class="surface-inset card-pad" style="display:flex;align-items:center;justify-content:space-between;gap:10px" aria-label="方案评价">' +
                  '<span style="font-size:var(--text-ui);font-weight:500">这组方案怎么样？</span>' +
                  '<div style="display:flex;gap:8px">' +
                    '<button type="button" class="pill" style="background:var(--bg-elevated)" aria-pressed="' + (ai.feedback === 'USEFUL' ? 'true' : 'false') + '" data-action="fbGood">' + I.icon('thumbUp', { size: 14, stroke: 1.9 }) + '<span>好用</span></button>' +
                    '<button type="button" class="pill" style="background:var(--bg-elevated)" aria-pressed="' + (ai.feedback === 'UNSUITABLE' ? 'true' : 'false') + '" data-action="fbBad">' + I.icon('thumbDown', { size: 14, stroke: 1.9 }) + '<span>不合适</span></button>' +
                  '</div>' +
                '</section>' +
              '</div>') +

          (noQuota
            ? '<div class="callout callout-urgent" data-live>' +
                I.icon('alert', { size: 18, stroke: 2 }) +
                '<p class="callout-body">今日 AI 调用额度已用完（10/10）。可查看历史方案或返回使用本地匹配。</p>' +
              '</div>'
            : '') +
        '</main>' +

        '<div class="bottom-bar">' +
          '<button type="button" class="btn btn-lg btn-primary btn-pill tabular" style="width:100%" data-action="again"' + (noQuota ? ' disabled' : '') + '>' +
            I.icon('refresh', { size: 17, stroke: 2 }) +
            '<span>换一批（扣 1&nbsp;次）</span>' +
          '</button>' +
        '</div>';

      let overlay = '';
      const selDish = batch.find(function (x) { return x.id === ai.deductDishId; });
      if (selDish) {
        overlay =
          '<div class="overlay-backdrop">' +
            '<button type="button" class="overlay-dismiss" data-close aria-label="关闭扣减预览" data-action="closeSheet"></button>' +
            '<div class="sheet-panel" role="dialog" aria-modal="true" aria-labelledby="ai-deduct-title">' +
              '<div class="sheet-grabber" aria-hidden="true"></div>' +
              '<h2 id="ai-deduct-title" style="font-size:1.125rem;font-weight:700">按「' + esc(selDish.name) + '」扣减库存</h2>' +
              '<p style="font-size:var(--text-micro);color:var(--text-secondary)">优先扣除临近过期批次，标注“适量”的调料不扣减。</p>' +
              '<div class="sheet-scroll">' +
                selDish.use.map(function (u) {
                  return '<div style="display:flex;justify-content:space-between;padding:9px 0;border-bottom:1px solid var(--border-hairline);font-size:var(--text-ui)">' +
                    '<span>' + esc(u.name) + '</span>' +
                    '<span class="tabular" style="color:var(--text-secondary)">−' + u.qty + '&nbsp;' + esc(u.unit) + '</span>' +
                  '</div>';
                }).join('') +
              '</div>' +
              '<button type="button" class="btn btn-lg btn-primary btn-pill" style="width:100%" data-action="confirmAiDeduct" data-autofocus>确认扣减库存</button>' +
            '</div>' +
          '</div>';
      } else if (ai.historyOpen) {
        overlay =
          '<div class="overlay-backdrop">' +
            '<button type="button" class="overlay-dismiss" data-close aria-label="关闭历史记录" data-action="closeHistory"></button>' +
            '<div class="sheet-panel" role="dialog" aria-modal="true" aria-labelledby="ai-hist-title">' +
              '<div class="sheet-grabber" aria-hidden="true"></div>' +
              '<div style="display:flex;align-items:center;justify-content:space-between">' +
                '<h2 id="ai-hist-title" style="font-size:1.125rem;font-weight:700">AI 配菜历史</h2>' +
                '<button type="button" class="icon-btn" aria-label="关闭" data-close data-action="closeHistory">' + I.icon('x', { size: 18, stroke: 2 }) + '</button>' +
              '</div>' +
              '<div class="sheet-scroll">' +
                ai.history.map(function (h) {
                  return '<div class="surface-inset" style="padding:10px 12px;border-radius:14px;display:flex;flex-direction:column;gap:4px">' +
                    '<div style="display:flex;justify-content:space-between;font-size:var(--text-micro);color:var(--text-secondary)">' +
                      '<span class="tabular">' + esc(h.date) + '</span>' +
                      '<span>' + (h.fb === 'USEFUL' ? '已评好用' : (h.fb === 'UNSUITABLE' ? '已评不合适' : '已留存')) + '</span>' +
                    '</div>' +
                    '<p style="font-size:var(--text-ui);font-weight:600">' + esc(h.dishes.join(' / ')) + '</p>' +
                    '<p style="font-size:var(--text-micro);color:var(--text-secondary)">输入：' + esc(h.input) + '</p>' +
                  '</div>';
                }).join('') +
              '</div>' +
            '</div>' +
          '</div>';
      }

      const actions = {
        again: function () { Store.refreshAiBatch(); },
        fbGood: function () { ai.feedback = 'USEFUL'; Store.toast('感谢反馈，将优化后续推荐'); },
        fbBad: function () { ai.feedback = 'UNSUITABLE'; Store.toast('已记录反馈'); },
        openHistory: function () { ai.historyOpen = true; FC.App.render(false); },
        closeHistory: function () { ai.historyOpen = false; FC.App.render(false); },
        closeSheet: function () { ai.deductDishId = null; FC.App.render(false); },
        confirmAiDeduct: function () { if (selDish) Store.deductInventoryByList(selDish.use, selDish.name); },
        demoTimeout: function () { Store.toggleAiDegraded(); }
      };

      batch.forEach(function (d) {
        actions['miss-' + d.id] = function () { Store.addMissingToShopping(d.miss, d.name); };
        actions['deduct-' + d.id] = function () { ai.deductDishId = d.id; FC.App.render(false); };
        actions['fav-' + d.id] = function () { Store.favoriteAiDish(d.id); };
      });

      return {
        view: view,
        overlay: overlay,
        demos: [
          { action: 'demoTimeout', label: ai.degraded ? '恢复 AI 正常推荐' : '模拟大模型 8 秒超时降级' }
        ],
        actions: actions
      };
    }
  };
})(window);
