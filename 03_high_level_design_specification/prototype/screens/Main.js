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

  const SEASONING_META = [
    { label: '已用完', color: 'var(--overdue-fg)', fill: 'var(--overdue-dot)' },
    { label: '快没了', color: 'var(--urgent-fg)', fill: 'var(--urgent-dot)' },
    { label: '约剩一半', color: 'var(--near-fg)', fill: 'var(--near-dot)' },
    { label: '充足', color: 'var(--fresh-fg)', fill: 'var(--fresh-dot)' }
  ];

  function renderBattery(level) {
    const lv = Math.max(0, Math.min(3, level == null ? 3 : level));
    const m = SEASONING_META[lv];
    return (
      '<span class="bat-wrap" aria-label="余量' + m.label + '">' +
        '<span style="display:inline-flex;align-items:center">' +
          '<span class="bat">' +
            '<span class="bat-cell" style="background:' + (lv >= 1 ? m.fill : 'var(--bg-surface)') + '"></span>' +
            '<span class="bat-cell" style="background:' + (lv >= 2 ? m.fill : 'var(--bg-surface)') + '"></span>' +
            '<span class="bat-cell" style="background:' + (lv >= 3 ? m.fill : 'var(--bg-surface)') + '"></span>' +
          '</span>' +
          '<span class="bat-cap"></span>' +
        '</span>' +
        '<span style="font-size:var(--text-micro);font-weight:700;color:' + m.color + ';min-width:44px;text-align:end">' + m.label + '</span>' +
      '</span>'
    );
  }

  FC.Screens.Main = {
    render: function (st, Store) {
      const all = st.inventory;
      const activeZone = st.fridge.zone;
      const kw = (st.fridge.query || '').trim().toLowerCase();
      const inZone = all.filter(function (i) {
        const zOk = activeZone === 'ALL'
          || (activeZone === 'SEASONING' ? i.cat === 'SEASONING' : (activeZone === 'OVERDUE' ? i.status === 'OVERDUE' : i.zone === activeZone));
        if (!zOk) return false;
        return !kw || i.name.toLowerCase().indexOf(kw) > -1;
      });
      const active = inZone
        .filter(function (i) { return i.status !== 'OVERDUE'; })
        .sort(function (a, b) { return STATUS_META[a.status].rank - STATUS_META[b.status].rank || a.daysLeft - b.daysLeft; });
      const overdue = inZone.filter(function (i) { return i.status === 'OVERDUE'; });
      const urgentAll = all.filter(function (i) { return i.status === 'URGENT'; });
      const overdueAll = all.filter(function (i) { return i.status === 'OVERDUE'; });
      const staleSeasonings = all.filter(function (i) { return i.cat === 'SEASONING' && (i.lastCheckedDays || 0) >= 14; });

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
              urgentAll.length + '&nbsp;件临期（' + esc(urgentAll.map(function (u) { return u.name; }).join('、')) + '）' +
              (overdueAll.length ? ' · ' + overdueAll.length + '&nbsp;件超期' : '') +
            '</span>' +
            '<span style="font-size:var(--text-micro);font-weight:700;white-space:nowrap;display:inline-flex;align-items:center;gap:2px">去配菜' + I.icon('chevronRight', { size: 14, stroke: 2 }) + '</span>' +
          '</a>'
        : '';

      const staleStrip = staleSeasonings.length > 0
        ? '<div class="callout callout-near" style="padding:9px 12px;align-items:center">' +
            I.icon('clock', { size: 16, stroke: 2 }) +
            '<span style="flex:1;min-width:0;font-size:var(--text-micro);line-height:1.45">' +
              '<strong>调料定期核查：</strong>' + esc(staleSeasonings.map(function (s) { return s.name; }).join('、')) + '已超 14 天未核对' +
            '</span>' +
            '<button type="button" class="btn btn-outline btn-sm btn-pill" style="flex:none" data-action="pod-SEASONING">去核对</button>' +
          '</div>'
        : '';

      const renderRow = function (it) {
        const m = STATUS_META[it.status];
        const zLabel = Store.ZONES[it.zone].label;
        const isSeasoning = it.cat === 'SEASONING';
        const barW = it.status === 'NORMAL' ? Math.max(12, Math.min(48, Math.round(100 - Math.min(it.daysLeft, 90)))) : m.pct;
        return (
          '<button type="button" class="timeline-row" data-action="open-' + it.id + '">' +
            A.categoryIcon(it.cat) +
            '<div style="flex:1;min-width:0">' +
              '<div style="display:flex;align-items:center;justify-content:space-between;gap:8px">' +
                '<span style="font-size:var(--text-body);font-weight:600;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">' + esc(it.name) + '</span>' +
                (isSeasoning
                  ? renderBattery(it.seasoningLevel)
                  : '<span class="tabular" style="font-size:var(--text-caption);font-weight:700;color:' + m.color + ';white-space:nowrap">' + formatCountdown(it) + '</span>') +
              '</div>' +
              '<div style="display:flex;align-items:center;justify-content:space-between;gap:8px;margin-top:2px">' +
                '<span class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">' + zLabel + ' · ' + it.qty + '&nbsp;' + esc(it.unit) + (it.price === 0 ? ' · 待补录金额' : '') + '</span>' +
                '<span class="tabular" style="font-size:var(--text-micro);color:var(--text-tertiary)">' + (isSeasoning ? (it.lastCheckedDays ? it.lastCheckedDays + ' 天前核对' : '今日已核对') : esc(it.due) + '&nbsp;到期') + '</span>' +
              '</div>' +
              (isSeasoning ? '' : '<div class="fresh-bar-track" aria-hidden="true"><div class="fresh-bar-fill" style="width:' + barW + '%;background:' + m.bar + '"></div></div>') +
            '</div>' +
          '</button>'
        );
      };

      const activeSection = active.length > 0
        ? '<div class="timeline-list">' + active.map(renderRow).join('') + '</div>'
        : '<div class="surface-inset card-pad" style="text-align:center;display:flex;flex-direction:column;align-items:center;gap:8px;padding:24px 16px">' +
            '<p style="font-size:var(--text-ui);font-weight:600">当前筛选暂无在库食材</p>' +
            '<p style="font-size:var(--text-caption);color:var(--text-secondary)">可切换分区、清空搜索或立即录入新食材。</p>' +
            '<a href="#AddItem" data-go="AddItem" class="btn btn-primary btn-sm btn-pill">立即录入</a>' +
          '</div>';

      const overdueSection = overdue.length > 0
        ? '<section class="section-stack" aria-label="待清理">' +
            '<div class="section-heading-row"><h2 class="section-heading">待清理 · 已超期（' + overdue.length + '）</h2></div>' +
            '<div class="timeline-list">' + overdue.map(renderRow).join('') + '</div>' +
          '</section>'
        : '';

      const filterPills = [
        { k: 'ALL', label: '全部' },
        { k: 'FRIDGE', label: '冷藏' },
        { k: 'FREEZER', label: '冷冻' },
        { k: 'AMBIENT', label: '常温' },
        { k: 'SEASONING', label: '调料' },
        { k: 'OVERDUE', label: '超期(' + overdueAll.length + ')' }
      ].map(function (fp) {
        return '<button type="button" class="pill" aria-pressed="' + (activeZone === fp.k ? 'true' : 'false') + '" data-action="pod-' + fp.k + '">' + fp.label + '</button>';
      }).join('');

      const view =
        '<header class="screen-header">' +
          '<div>' +
            '<h1 class="screen-title">我的冰箱</h1>' +
            '<p class="screen-sub tabular">在库&nbsp;' + all.length + '&nbsp;件 · 提醒&nbsp;' + esc(st.user.remindTime) + '</p>' +
          '</div>' +
          '<div class="stepper-compact" role="group" aria-label="快速切换居家人数">' +
            '<button type="button" class="stepper-compact-btn" aria-label="减少居家人数" data-action="lessPeople">' + I.icon('minus', { size: 14, stroke: 2 }) + '</button>' +
            '<span class="stepper-compact-val tabular">' + st.user.people + '&nbsp;人</span>' +
            '<button type="button" class="stepper-compact-btn" aria-label="增加居家人数" data-action="morePeople">' + I.icon('plus', { size: 14, stroke: 2 }) + '</button>' +
          '</div>' +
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

          '<label class="search-pill">' +
            '<span style="color:var(--text-tertiary);display:grid;place-items:center">' + I.icon('search', { size: 16, stroke: 1.9 }) + '</span>' +
            '<span class="sr-only">搜索冰箱食材</span>' +
            '<input id="fridge-search" class="search-input" type="search" placeholder="搜食材或调料，点击条目更新余量" value="' + esc(st.fridge.query) + '" data-input="fridgeSearch">' +
            (st.fridge.query ? '<button type="button" class="icon-btn" style="width:32px;height:32px" aria-label="清空搜索" data-action="clearFridgeSearch">' + I.icon('x', { size: 15, stroke: 2 }) + '</button>' : '') +
          '</label>' +

          '<div class="peeking-scroller" role="group" aria-label="按存放分区或专题筛选">' + filterPills + '</div>' +
          staleStrip +
          overdueSection +
          (activeZone !== 'OVERDUE'
            ? '<section class="section-stack" aria-label="保鲜时间轴">' +
                '<div class="section-heading-row">' +
                  '<h2 class="section-heading tabular">' + (activeZone === 'ALL' ? '全部在库' : (activeZone === 'SEASONING' ? '常备调料' : Store.ZONES[activeZone].label + '在库')) + ' · ' + active.length + '&nbsp;件</h2>' +
                '</div>' +
                activeSection +
              '</section>'
            : '') +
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

        const isSeasoningSel = sel.cat === 'SEASONING';
        const conv = Store.UNIT_CONVERSION[sel.unit];
        const useUnit = st.fridge.useUnit || sel.unit;
        const deductEq = Store.toItemUnit(st.fridge.useQty, useUnit, sel.unit);
        const remainAfter = Math.max(0, +(sel.qty - deductEq).toFixed(2));

        let quickRowHtml = '';
        if (!isSeasoningSel) {
          if (conv) {
            const unitSwitchHtml = conv.units.map(function (u) {
              return '<button type="button" class="pill" style="min-height:28px;padding:0 10px;font-size:var(--text-micro)" aria-pressed="' + (useUnit === u ? 'true' : 'false') + '" data-action="uUnit-' + u + '">' + u + '</button>';
            }).join('');
            const presetHtml = conv.presets.map(function (pVal) {
              const pInUseUnit = Store.toItemUnit(pVal, conv.small, useUnit);
              const maxInUseUnit = Store.toItemUnit(sel.qty, sel.unit, useUnit);
              const disabled = pInUseUnit > maxInUseUnit + 0.0001;
              return '<button type="button" class="pill tabular" style="min-height:30px;padding:0 10px;font-size:var(--text-micro);flex:1;justify-content:center" data-action="uPreset-' + pVal + '"' + (disabled ? ' disabled' : '') + '>' + pVal + '&nbsp;' + conv.small + '</button>';
            }).join('');
            quickRowHtml =
              '<div class="section-stack" style="gap:8px">' +
                '<div style="display:flex;align-items:center;justify-content:space-between;gap:8px">' +
                  '<span style="font-size:var(--text-micro);color:var(--text-secondary)">' + (conv.factor > 1 ? '大单位已默认切至小单位（' + conv.small + '）' : '支持同组单位自动换算') + '</span>' +
                  '<div style="display:flex;gap:4px" role="group" aria-label="切换扣减单位">' + unitSwitchHtml + '</div>' +
                '</div>' +
                '<div style="display:flex;gap:6px">' + presetHtml + '</div>' +
              '</div>';
          } else {
            const ratios = [
              { k: '25', label: '用了 1/4', r: 0.25 },
              { k: '50', label: '用了一半', r: 0.5 },
              { k: '75', label: '用了 3/4', r: 0.75 },
              { k: '100', label: '全部', r: 1 }
            ];
            quickRowHtml =
              '<div class="section-stack" style="gap:6px">' +
                '<span style="font-size:var(--text-micro);color:var(--text-secondary)">计件快捷比例估算（支持两位小数）：</span>' +
                '<div style="display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:6px">' +
                  ratios.map(function (rt) {
                    const targetVal = +(sel.qty * rt.r).toFixed(2);
                    const on = Math.abs(st.fridge.useQty - targetVal) < 0.01;
                    return '<button type="button" class="pill" style="min-height:32px;padding:0 6px;font-size:var(--text-micro);justify-content:center" aria-pressed="' + (on ? 'true' : 'false') + '" data-action="uRatio-' + rt.k + '">' + rt.label + '</button>';
                  }).join('') +
                '</div>' +
              '</div>';
          }
        }

        const controlHtml = isSeasoningSel
          ? '<div class="section-stack" style="gap:8px">' +
              '<p style="font-size:var(--text-caption);color:var(--text-secondary)">点击四档余量格一键更新常备调料余量：</p>' +
              '<div style="display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:8px">' +
                [3, 2, 1, 0].map(function (lv) {
                  return '<button type="button" class="btn ' + (sel.seasoningLevel === lv ? 'btn-primary' : 'btn-secondary') + ' btn-sm" data-action="sLv-' + lv + '">' + SEASONING_META[lv].label + '</button>';
                }).join('') +
              '</div>' +
              '<button type="button" class="btn btn-outline btn-pill" style="width:100%" data-action="addSeasoningShop">缺料了，加入采购清单</button>' +
            '</div>'
          : '<div class="surface-inset" style="display:flex;align-items:center;justify-content:space-between;padding:8px 12px;border-radius:14px">' +
              '<div>' +
                '<span style="font-size:var(--text-ui);font-weight:500;display:block">本次扣减</span>' +
                '<span class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">扣后预计剩余 ' + remainAfter + '&nbsp;' + esc(sel.unit) + '</span>' +
              '</div>' +
              '<div class="stepper">' +
                '<button type="button" class="stepper-btn" aria-label="减少扣减数量" data-action="decQty">' + I.icon('minus', { size: 15, stroke: 2 }) + '</button>' +
                '<span class="stepper-val tabular">' + st.fridge.useQty + '&nbsp;' + esc(useUnit) + '</span>' +
                '<button type="button" class="stepper-btn" aria-label="增加扣减数量" data-action="incQty">' + I.icon('plus', { size: 15, stroke: 2 }) + '</button>' +
              '</div>' +
            '</div>' +
            quickRowHtml +
            '<div style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px">' +
              '<button type="button" class="btn btn-primary" data-action="consume" data-autofocus>扣减库存</button>' +
              '<button type="button" class="btn btn-secondary" data-action="finish">全部用完</button>' +
              '<button type="button" class="btn btn-danger-soft" data-action="waste">过期丢弃</button>' +
            '</div>' +
            '<button type="button" class="btn btn-outline btn-pill" style="width:100%" data-action="cookWithSel">用这项食材去配菜</button>';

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
                (isSeasoningSel ? renderBattery(sel.seasoningLevel) : '<span class="tabular" style="font-size:var(--text-caption);font-weight:700;color:' + m.color + '">' + formatCountdown(sel) + '</span>') +
              '</div>' +
              priceHtml +
              controlHtml +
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
        lessPeople: function () { Store.setPeople(st.user.people - 1); },
        morePeople: function () { Store.setPeople(st.user.people + 1); },
        fridgeSearch: function (el) { st.fridge.query = el.value; FC.App.render(false); },
        clearFridgeSearch: function () { st.fridge.query = ''; FC.App.render(false); },
        addSeasoningShop: function () { if (sel) { Store.addShoppingQuick(sel.name + ' 1 瓶'); Store.closeItemSheet(); } },
        cookWithSel: function () {
          if (sel) {
            st.tonight.picked = [sel.name];
            Store.closeItemSheet();
            FC.App.go('Tonight', true);
          }
        },
        'pod-ALL': function () { Store.setZone('ALL'); },
        'pod-SEASONING': function () { Store.setZone(st.fridge.zone === 'SEASONING' ? 'ALL' : 'SEASONING'); },
        'pod-OVERDUE': function () { Store.setZone(st.fridge.zone === 'OVERDUE' ? 'ALL' : 'OVERDUE'); }
      };
      [0, 1, 2, 3].forEach(function (lv) {
        actions['sLv-' + lv] = function () { if (sel) Store.setSeasoningLevel(sel.id, lv); };
      });
      if (sel && Store.UNIT_CONVERSION[sel.unit]) {
        const convAct = Store.UNIT_CONVERSION[sel.unit];
        convAct.units.forEach(function (u) {
          actions['uUnit-' + u] = function () { Store.setUseUnit(u); };
        });
        convAct.presets.forEach(function (pVal) {
          actions['uPreset-' + pVal] = function () {
            st.fridge.useUnit = convAct.small;
            Store.setUseQty(pVal);
          };
        });
      }
      [{ k: '25', r: 0.25 }, { k: '50', r: 0.5 }, { k: '75', r: 0.75 }, { k: '100', r: 1 }].forEach(function (rt) {
        actions['uRatio-' + rt.k] = function () { Store.setUseRatio(rt.r); };
      });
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
