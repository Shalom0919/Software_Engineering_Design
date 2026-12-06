/* ==========================================================================
   mp08_shopping — Apple Reminders 通透清单、耗速提醒与悬浮转换胶囊 (UC-08)
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const esc = FC.esc;

  FC.Screens.Shopping = {
    render: function (st, Store) {
      const p = st.user.people;
      const items = st.shopping.items;
      const boughtCount = items.filter(function (i) { return i.bought; }).length;
      const hasErr = !!st.shopping.addError;

      const itemsHtml = items.map(function (it) {
        const adv = it.adviceCat ? st.report.advices[it.adviceCat] : null;
        const showAdvice = adv && adv.status !== 'IGNORED';
        const scaledQty = showAdvice && it.adviceEnabled ? Math.round(it.qty * 0.8 * 10) / 10 : it.qty;
        const srcText = it.sources && it.sources.length
          ? '来自菜谱：' + it.sources.join('、') + (it.sources.length > 1 ? '（已合并）' : '')
          : (it.sourceText || '手动添加');

        let expiryTipHtml = '';
        if (it.shelfDays && it.baseDaysAt4) {
          const estDays = Math.round(it.baseDaysAt4 * 4 / p);
          if (estDays > it.shelfDays) {
            expiryTipHtml =
              '<div class="callout callout-near" style="margin-inline-start:34px;padding:8px 10px;border-radius:12px">' +
                I.icon('clock', { size: 15, stroke: 2 }) +
                '<p class="callout-body tabular" style="font-size:var(--text-micro)">' +
                  '<strong style="font-weight:600">防过期提醒：</strong>当前 ' + p + '&nbsp;人在家，按历史习惯（4&nbsp;人约 ' + it.baseDaysAt4 + '&nbsp;天喝完），这瓶预计需 ' + estDays + '&nbsp;天，超过保质期 ' + it.shelfDays + '&nbsp;天，建议改买小瓶。' +
                '</p>' +
              '</div>';
          }
        }

        let adviceHtml = '';
        if (showAdvice) {
          adviceHtml =
            '<label style="margin-inline-start:34px;display:flex;align-items:center;gap:10px;min-height:42px;padding:7px 10px;border-radius:12px;background:var(--ice-bg);color:var(--ice-fg);font-size:var(--text-micro);line-height:1.45;cursor:pointer">' +
              '<input type="checkbox" style="width:17px;height:17px;accent-color:var(--ice-dot);margin:0"' + (it.adviceEnabled ? ' checked' : '') + ' data-change="adv-' + it.id + '">' +
              '<span><strong style="font-weight:600">按上月建议少买 2 成</strong>（' + esc(adv.reason) + '）</span>' +
            '</label>';
        }

        return (
          '<div class="rem-row">' +
            '<div style="display:flex;align-items:center;gap:6px">' +
              '<label class="rem-check-label" style="flex:1;min-width:0">' +
                '<input type="checkbox" class="rem-checkbox"' + (it.bought ? ' checked' : '') + ' data-change="tog-' + it.id + '">' +
                '<span style="flex:1;min-width:0;font-size:var(--text-body);font-weight:500;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;' + (it.bought ? 'color:var(--text-tertiary);text-decoration:line-through' : 'color:var(--text-primary)') + '">' + esc(it.name) + '</span>' +
              '</label>' +
              '<div class="stepper-compact" aria-label="调整数量">' +
                '<button type="button" class="stepper-compact-btn" style="width:26px;height:26px" aria-label="减少数量" data-action="dec-' + it.id + '">' + I.icon('minus', { size: 12, stroke: 2 }) + '</button>' +
                '<span class="tabular" style="min-width:44px;text-align:center;font-size:var(--text-micro);font-weight:700;color:var(--text-secondary)">' + scaledQty + '&nbsp;' + esc(it.unit) + '</span>' +
                '<button type="button" class="stepper-compact-btn" style="width:26px;height:26px" aria-label="增加数量" data-action="inc-' + it.id + '">' + I.icon('plus', { size: 12, stroke: 2 }) + '</button>' +
              '</div>' +
              '<button type="button" class="icon-btn" style="width:28px;height:28px;color:var(--danger-text)" aria-label="删除' + esc(it.name) + '" data-action="rm-' + it.id + '">' + I.icon('x', { size: 14, stroke: 2 }) + '</button>' +
            '</div>' +
            '<p style="margin-inline-start:34px;font-size:var(--text-micro);color:var(--text-secondary)">' + esc(srcText) + '</p>' +
            expiryTipHtml +
            adviceHtml +
          '</div>'
        );
      }).join('');

      const staples = [
        { key: 'onion', label: '葱 1 把' },
        { key: 'ginger', label: '姜 1 块' },
        { key: 'soy', label: '生抽 1 瓶' },
        { key: 'wine', label: '料酒 1 瓶' }
      ];

      const view =
        '<header class="screen-header">' +
          '<div>' +
            '<h1 class="screen-title">采购清单</h1>' +
            '<p class="screen-sub" style="display:flex;align-items:center;gap:4px;color:' + (st.user.offlineMode ? 'var(--near-fg)' : 'var(--fresh-fg)') + '">' +
              (st.user.offlineMode ? I.icon('wifiOff', { size: 13, stroke: 2 }) + '<span>离线模式 · 本地暂存，联网同步</span>' : '<span>已缓存本地 · 弱网可看可勾选</span>') +
            '</p>' +
          '</div>' +
          '<div class="stepper-compact" role="group" aria-label="切换居家用餐人数">' +
            '<button type="button" class="stepper-compact-btn" aria-label="减少居家人数" data-action="lessP">' + I.icon('minus', { size: 14, stroke: 2 }) + '</button>' +
            '<span class="stepper-compact-val tabular">' + p + '&nbsp;人</span>' +
            '<button type="button" class="stepper-compact-btn" aria-label="增加居家人数" data-action="moreP">' + I.icon('plus', { size: 14, stroke: 2 }) + '</button>' +
          '</div>' +
        '</header>' +

        '<main class="screen-scroll has-floating-cta" id="main">' +
          '<form style="display:flex;gap:8px;align-items:center" data-submit="addQuick" novalidate>' +
            '<label for="shop-quick-input" class="sr-only">添加待采购食材</label>' +
            '<input id="shop-quick-input" class="text-input" type="text" name="newItem" placeholder="快速添加，如：葱 1 把" value="' + esc(st.shopping.addInput) + '" aria-invalid="' + (hasErr ? 'true' : 'false') + '"' + (hasErr ? ' aria-describedby="shop-add-err"' : '') + ' style="flex:1;background:var(--bg-surface);border-color:transparent;border-radius:999px">' +
            '<button type="submit" class="btn btn-primary btn-pill" style="flex:none">添加</button>' +
          '</form>' +
          (hasErr ? '<p id="shop-add-err" class="field-error" data-live>' + I.icon('alert', { size: 16, stroke: 2 }) + '<span>' + esc(st.shopping.addError) + '</span></p>' : '') +

          '<section class="surface-inset" style="padding:8px 12px;border-radius:14px;display:flex;align-items:center;gap:6px;flex-wrap:wrap" aria-label="常备调料快补">' +
            '<span style="font-size:var(--text-micro);color:var(--text-secondary);font-weight:600">常备调料快补：</span>' +
            staples.map(function (s) {
              return '<button type="button" class="pill" style="min-height:28px;padding:0 10px;font-size:var(--text-micro)" data-action="staple-' + s.key + '">+ ' + esc(s.label.split(' ')[0]) + '</button>';
            }).join('') +
          '</section>' +

          '<section aria-label="待采购食材列表">' +
            (items.length ? itemsHtml : '<div class="surface-inset" style="padding:28px 16px;text-align:center;display:flex;flex-direction:column;align-items:center;gap:10px"><p style="font-size:var(--text-ui);font-weight:600">采购清单为空</p><p style="font-size:var(--text-caption);color:var(--text-secondary)">在上方添加食材，或从菜谱详情一键导入缺料。</p><a href="#Discover" data-go="Discover" class="btn btn-outline btn-sm btn-pill">去挑几道菜</a></div>') +
          '</section>' +

          '<p style="font-size:var(--text-micro);color:var(--text-secondary)">' +
            '同名食材已自动合并。<a href="#Discover" data-go="Discover" style="font-weight:600;margin-inline-start:4px;white-space:nowrap">从菜谱生成清单 ›</a>' +
          '</p>' +
        '</main>' +

        '<div class="floating-transfer-wrap">' +
          '<button type="button" class="btn btn-lg btn-primary btn-pill tabular" style="width:100%;box-shadow:var(--shadow-float)" data-action="transfer"' + (boughtCount === 0 ? ' disabled' : '') + '>' +
            (boughtCount > 0 ? '已买到 ' + boughtCount + '&nbsp;项 · 一键转入冰箱' : '勾选已买到的食材后可转入冰箱') +
          '</button>' +
        '</div>';

      const actions = {
        lessP: function () { Store.setPeople(p - 1); },
        moreP: function () { Store.setPeople(p + 1); },
        transfer: function () { Store.transferBoughtToPreEntry(); },
        demoOffline: function () { st.user.offlineMode = !st.user.offlineMode; FC.App.render(false); },
        addQuick: function (form) {
          const input = form.querySelector('#shop-quick-input');
          st.shopping.addInput = input.value;
          const ok = Store.addShoppingQuick(input.value);
          if (!ok && input) input.focus();
        }
      };

      staples.forEach(function (s) {
        actions['staple-' + s.key] = function () { Store.addShoppingQuick(s.label); };
      });
      items.forEach(function (it) {
        actions['tog-' + it.id] = function () { Store.toggleBought(it.id); };
        actions['adv-' + it.id] = function () { Store.toggleItemAdvice(it.id); };
        actions['dec-' + it.id] = function () { Store.stepShoppingQty(it.id, -1); };
        actions['inc-' + it.id] = function () { Store.stepShoppingQty(it.id, 1); };
        actions['rm-' + it.id] = function () { Store.removeShoppingItem(it.id); };
      });

      return {
        view: view,
        demos: [
          { action: 'demoOffline', label: st.user.offlineMode ? '恢复联网状态' : '模拟弱网离线模式' }
        ],
        actions: actions
      };
    }
  };
})(window);
