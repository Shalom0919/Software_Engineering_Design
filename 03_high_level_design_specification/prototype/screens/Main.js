/* ==========================================================================
   mp02_fridge — 可视化分舱冰箱 & 保鲜刻度时间轴 (UC-04, UC-06)
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const A = FC.Artwork;
  const esc = FC.esc;

  const STATUS_META = {
    URGENT: { color: 'var(--urgent-fg)', bar: 'var(--urgent-dot)', pct: 92, rank: 0 },
    NEAR: { color: 'var(--near-fg)', bar: 'var(--near-dot)', pct: 68, rank: 1 },
    NORMAL: { color: 'var(--fresh-fg)', bar: 'var(--fresh-dot)', pct: 32, rank: 2 },
    OVERDUE: { color: 'var(--overdue-fg)', bar: 'var(--overdue-dot)', pct: 100, rank: 3 }
  };

  function formatCountdown(it) {
    if (it.status === 'OVERDUE') return '超期\u00A0' + Math.abs(it.daysLeft) + '\u00A0天';
    if (it.daysLeft === 0) return '今天到期';
    return '剩\u00A0' + it.daysLeft + '\u00A0天';
  }

  FC.Screens.Main = {
    render: function (st, Store) {
      const all = st.inventory;
      const activeZone = st.fridge.zone;
      const inZone = all.filter(function (i) { return activeZone === 'ALL' || i.zone === activeZone; });
      const active = inZone
        .filter(function (i) { return i.status !== 'OVERDUE'; })
        .sort(function (a, b) { return STATUS_META[a.status].rank - STATUS_META[b.status].rank || a.daysLeft - b.daysLeft; });
      const overdue = inZone.filter(function (i) { return i.status === 'OVERDUE'; });
      const urgentAll = all.filter(function (i) { return i.status === 'URGENT'; });

      const pods = [
        { k: 'FRIDGE', name: '冷藏舱', temp: '4°C' },
        { k: 'FREEZER', name: '冷冻舱', temp: '-18°C' },
        { k: 'AMBIENT', name: '常温柜', temp: '22°C' }
      ].map(function (p) {
        const list = all.filter(function (i) { return i.zone === p.k; });
        const hasUrgent = list.some(function (i) { return i.status === 'URGENT'; });
        const on = activeZone === p.k;
        return (
          '<button type="button" class="fridge-pod" aria-pressed="' + (on ? 'true' : 'false') + '" data-action="pod-' + p.k + '">' +
            '<div class="fridge-pod-top">' +
              '<span class="fridge-pod-temp tabular">' + p.temp + '</span>' +
              (hasUrgent ? '<span class="badge-dot" style="background:var(--urgent-dot)" aria-label="含临期食材"></span>' : '') +
            '</div>' +
            '<div>' +
              '<p style="font-size:var(--text-caption);font-weight:600">' + p.name + '</p>' +
              '<p class="tabular" style="font-size:1.1875rem;font-weight:700;line-height:1.2;margin-top:2px">' + list.length + '<span style="font-size:var(--text-micro);font-weight:500;opacity:0.72;margin-inline-start:3px">件</span></p>' +
            '</div>' +
          '</button>'
        );
      }).join('');

      const urgentStrip = urgentAll.length > 0
        ? '<a href="#Tonight" data-go="Tonight" class="urgent-strip">' +
            I.icon('alert', { size: 17, stroke: 2 }) +
            '<span class="tabular" style="flex:1;min-width:0;font-size:var(--text-caption);font-weight:600;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">' +
              urgentAll.length + '&nbsp;件临期：' + esc(urgentAll.map(function (u) { return u.name; }).join('、')) +
            '</span>' +
            '<span style="font-size:var(--text-micro);font-weight:700;white-space:nowrap;display:inline-flex;align-items:center;gap:2px">去配菜' + I.icon('chevronRight', { size: 14, stroke: 2 }) + '</span>' +
          '</a>'
        : '';

      const renderRow = function (it) {
        const m = STATUS_META[it.status];
        const zLabel = Store.ZONES[it.zone].label;
        const barW = it.status === 'NORMAL' ? Math.max(12, Math.min(48, Math.round(100 - Math.min(it.daysLeft, 90)))) : m.pct;
        return (
          '<button type="button" class="timeline-row" data-action="open-' + it.id + '">' +
            A.categoryIcon(it.cat) +
            '<div style="flex:1;min-width:0">' +
              '<div style="display:flex;align-items:baseline;justify-content:space-between;gap:8px">' +
                '<span style="font-size:var(--text-body);font-weight:600;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">' + esc(it.name) + '</span>' +
                '<span class="tabular" style="font-size:var(--text-caption);font-weight:700;color:' + m.color + ';white-space:nowrap">' + formatCountdown(it) + '</span>' +
              '</div>' +
              '<div style="display:flex;align-items:center;justify-content:space-between;gap:8px;margin-top:2px">' +
                '<span class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">' + zLabel + ' · ' + it.qty + '&nbsp;' + esc(it.unit) + (it.price === 0 ? ' · 待补录金额' : '') + '</span>' +
                '<span class="tabular" style="font-size:var(--text-micro);color:var(--text-tertiary)">' + esc(it.due) + '&nbsp;到期</span>' +
              '</div>' +
              '<div class="fresh-bar-track" aria-hidden="true">' +
                '<div class="fresh-bar-fill" style="width:' + barW + '%;background:' + m.bar + '"></div>' +
              '</div>' +
            '</div>' +
          '</button>'
        );
      };

      const activeSection = active.length > 0
        ? '<div class="timeline-list">' + active.map(renderRow).join('') + '</div>'
        : '<div class="surface-inset card-pad" style="text-align:center;display:flex;flex-direction:column;align-items:center;gap:8px;padding:24px 16px">' +
            '<p style="font-size:var(--text-ui);font-weight:600">当前分区暂无在库食材</p>' +
            '<p style="font-size:var(--text-caption);color:var(--text-secondary)">可手动录入或通过小票、账单快速导入。</p>' +
            '<a href="#AddItem" data-go="AddItem" class="btn btn-primary btn-sm btn-pill">立即录入</a>' +
          '</div>';

      const overdueSection = overdue.length > 0
        ? '<section class="section-stack" aria-label="待清理">' +
            '<div class="section-heading-row"><h2 class="section-heading">已超期 · 待清理</h2></div>' +
            '<div class="timeline-list">' + overdue.map(renderRow).join('') + '</div>' +
          '</section>'
        : '';

      const view =
        '<header class="screen-header">' +
          '<div>' +
            '<h1 class="screen-title">我的冰箱</h1>' +
            '<p class="screen-sub tabular">居家&nbsp;' + st.user.people + '&nbsp;人 · 在库&nbsp;' + all.length + '&nbsp;件</p>' +
          '</div>' +
          '<a href="#Me" data-go="Me" class="header-pill-link tabular">' +
            I.icon('bell', { size: 14, stroke: 2 }) +
            '<span>' + esc(st.user.remindTime) + '</span>' +
          '</a>' +
        '</header>' +

        '<main class="screen-scroll ' + (st.ui.undoMsg ? 'has-undo' : 'has-dock') + '" id="main">' +
          '<section class="pod-grid" aria-label="冰箱分区概览">' + pods + '</section>' +
          urgentStrip +
          '<section class="qa-circle-row" aria-label="快捷入库">' +
            '<a class="qa-circle-link" href="#AddItem" data-go="AddItem"><span class="qa-circle-icon">' + I.icon('plus', { size: 20, stroke: 1.9 }) + '</span><span>手动入库</span></a>' +
            '<a class="qa-circle-link" href="#PreEntry" data-go="PreEntry"><span class="qa-circle-icon">' + I.icon('receipt', { size: 20, stroke: 1.9 }) + '</span><span>同步账单</span></a>' +
            '<a class="qa-circle-link" href="#PreEntry" data-go="PreEntry"><span class="qa-circle-icon">' + I.icon('camera', { size: 20, stroke: 1.9 }) + '</span><span>拍小票</span></a>' +
            '<a class="qa-circle-link" href="#AddItem" data-go="AddItem"><span class="qa-circle-icon">' + I.icon('barcode', { size: 20, stroke: 1.9 }) + '</span><span>扫码入库</span></a>' +
          '</section>' +

          '<section class="section-stack" aria-label="保鲜时间轴">' +
            '<div class="section-heading-row">' +
              '<h2 class="section-heading tabular">' + (activeZone === 'ALL' ? '全部在库' : Store.ZONES[activeZone].label + '在库') + ' · ' + active.length + '&nbsp;件</h2>' +
              (activeZone !== 'ALL' ? '<button type="button" class="btn-ghost" style="border:0;min-height:32px;padding:0 8px;border-radius:8px;font-size:var(--text-micro);font-weight:600" data-action="pod-ALL">显示全部</button>' : '') +
            '</div>' +
            activeSection +
          '</section>' +
          overdueSection +
        '</main>';

      // Action Sheet
      const sel = all.find(function (x) { return x.id === st.fridge.selectedId; });
      let overlay = '';
      if (sel) {
        const m = STATUS_META[sel.status];
        const zLabel = Store.ZONES[sel.zone].label;
        const priceHtml = sel.price === 0
          ? '<form class="surface-inset" style="padding:10px 12px;display:flex;align-items:center;gap:8px" data-submit="savePrice">' +
              '<label for="topup-price" style="font-size:var(--text-caption);color:var(--text-secondary);white-space:nowrap">补录金额</label>' +
              '<input id="topup-price" type="text" inputmode="decimal" name="price" class="text-input" style="min-height:38px;flex:1" placeholder="如 18.50" value="' + esc(st.fridge.priceInput) + '">' +
              '<button type="submit" class="btn btn-primary btn-sm">保存</button>' +
            '</form>'
          : '';

        overlay =
          '<div class="overlay-backdrop">' +
            '<button type="button" class="overlay-dismiss" data-close aria-label="关闭操作面板" data-action="closeSheet"></button>' +
            '<div class="sheet-panel" role="dialog" aria-modal="true" aria-labelledby="sheet-item-title">' +
              '<div class="sheet-grabber" aria-hidden="true"></div>' +
              '<div style="display:flex;align-items:center;justify-content:space-between;gap:10px">' +
                '<div style="display:flex;align-items:center;gap:12px;min-width:0">' +
                  A.categoryIcon(sel.cat) +
                  '<div style="min-width:0">' +
                    '<h2 id="sheet-item-title" style="font-size:1.125rem;font-weight:700">' + esc(sel.name) + '</h2>' +
                    '<p class="tabular" style="font-size:var(--text-caption);color:var(--text-secondary)">' +
                      zLabel + ' · ' + sel.qty + '&nbsp;' + esc(sel.unit) + ' · ' + esc(sel.due) + '&nbsp;到期' +
                      (sel.price > 0 ? ' · ¥' + sel.price.toFixed(2) : '') +
                    '</p>' +
                  '</div>' +
                '</div>' +
                '<span class="tabular" style="font-size:var(--text-caption);font-weight:700;color:' + m.color + '">' + formatCountdown(sel) + '</span>' +
              '</div>' +
              priceHtml +
              '<div class="surface-inset" style="display:flex;align-items:center;justify-content:space-between;padding:8px 12px;border-radius:14px">' +
                '<span style="font-size:var(--text-ui);font-weight:500">本次扣减</span>' +
                '<div class="stepper">' +
                  '<button type="button" class="stepper-btn" aria-label="减少扣减数量" data-action="decQty">' + I.icon('minus', { size: 15, stroke: 2 }) + '</button>' +
                  '<span class="stepper-val tabular">' + st.fridge.useQty + '&nbsp;' + esc(sel.unit) + '</span>' +
                  '<button type="button" class="stepper-btn" aria-label="增加扣减数量" data-action="incQty">' + I.icon('plus', { size: 15, stroke: 2 }) + '</button>' +
                '</div>' +
              '</div>' +
              '<div style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px">' +
                '<button type="button" class="btn btn-primary" data-action="consume" data-autofocus>扣减库存</button>' +
                '<button type="button" class="btn btn-secondary" data-action="finish">全部用完</button>' +
                '<button type="button" class="btn btn-danger-soft" data-action="waste">过期丢弃</button>' +
              '</div>' +
            '</div>' +
          '</div>';
      }

      const actions = {
        closeSheet: function () { Store.closeItemSheet(); },
        decQty: function () { Store.stepUseQty(-1); },
        incQty: function () { Store.stepUseQty(1); },
        consume: function () { Store.consumeSelected(); },
        finish: function () { Store.finishSelected(); },
        waste: function () { Store.discardSelected(); },
        savePrice: function (form) { Store.saveItemPrice(form.querySelector('[name="price"]').value); },
        'pod-ALL': function () { Store.setZone('ALL'); }
      };
      ['FRIDGE', 'FREEZER', 'AMBIENT'].forEach(function (k) {
        actions['pod-' + k] = function () {
          Store.setZone(st.fridge.zone === k ? 'ALL' : k);
        };
      });
      all.forEach(function (it) {
        actions['open-' + it.id] = function () { Store.openItemSheet(it.id); };
      });

      return { view: view, overlay: overlay, actions: actions };
    }
  };
})(window);
