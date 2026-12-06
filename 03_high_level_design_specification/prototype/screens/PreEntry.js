/* ==========================================================================
   mp04_pre_entry — 账单对账、双轨分流开关与低置信度复核 (UC-05, U5, U6)
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const esc = FC.esc;

  FC.Screens.PreEntry = {
    render: function (st, Store) {
      const pe = st.preEntry;
      const foods = pe.items.filter(function (x) { return x.type === 'FOOD'; });
      const nons = pe.items.filter(function (x) { return x.type === 'NON_FOOD'; });
      const sum = pe.items.reduce(function (a, x) { return a + x.price; }, 0);
      const showDeviation = pe.orderTotal > 0 && Math.abs(pe.orderTotal - sum) / pe.orderTotal > 0.05;
      const devPct = pe.orderTotal > 0 ? (Math.abs(pe.orderTotal - sum) / pe.orderTotal * 100).toFixed(1) : '0.0';
      const pendingReviews = foods.filter(function (x) { return x.review; });
      const blocked = pendingReviews.length > 0 || (showDeviation && !pe.totalChecked);

      const reconBlock = showDeviation
        ? '<section class="callout callout-near" style="flex-direction:column;gap:8px" aria-label="总额核对">' +
            '<div class="recon-strip" style="width:100%;border-bottom-color:oklch(0.6 0.08 75 / 0.25)">' +
              '<div><span style="font-size:0.6875rem;opacity:0.8;display:block">明细合计</span><strong class="tabular" style="font-size:var(--text-ui)">¥' + sum.toFixed(2) + '</strong></div>' +
              '<div><span style="font-size:0.6875rem;opacity:0.8;display:block">订单实付</span><strong class="tabular" style="font-size:var(--text-ui)">¥' + pe.orderTotal.toFixed(2) + '</strong></div>' +
              '<div style="text-align:end"><span style="font-size:0.6875rem;opacity:0.8;display:block">偏差</span><strong class="tabular" style="font-size:var(--text-ui)">+' + devPct + '%</strong></div>' +
            '</div>' +
            '<label style="display:flex;align-items:center;gap:10px;min-height:40px;cursor:pointer;font-size:var(--text-caption);font-weight:500">' +
              '<input type="checkbox" style="width:18px;height:18px;accent-color:var(--cta-bg)" data-total-check' + (pe.totalChecked ? ' checked' : '') + ' data-change="toggleTotal">' +
              '<span>已核对总额，差额为配送费或满减</span>' +
            '</label>' +
          '</section>'
        : '';

      const renderTriageRow = function (it) {
        const isFood = it.type === 'FOOD';
        return (
          '<div class="triage-row' + (it.review ? ' is-review' : '') + '">' +
            '<div style="display:flex;align-items:center;gap:8px">' +
              '<span style="flex:1;min-width:0;font-size:var(--text-body);font-weight:600;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">' + esc(it.name) + '</span>' +
              '<span class="tabular" style="font-size:var(--text-ui);font-weight:600">' + (it.price > 0 ? '¥' + it.price.toFixed(2) : '¥0.00') + '</span>' +
              '<div class="mini-switch" role="group" aria-label="归类为食材或日用品">' +
                '<button type="button" class="mini-switch-btn" aria-pressed="' + (isFood ? 'true' : 'false') + '" data-action="setFood-' + it.id + '">食材</button>' +
                '<button type="button" class="mini-switch-btn" aria-pressed="' + (!isFood ? 'true' : 'false') + '" data-action="setNon-' + it.id + '">日用</button>' +
              '</div>' +
            '</div>' +
            '<div style="display:flex;align-items:center;justify-content:space-between;gap:8px">' +
              '<span class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">' + it.qty + '&nbsp;' + esc(it.unit) + ' · ' + esc(it.meta) + '</span>' +
              (it.review ? '<button type="button" class="btn btn-primary btn-sm btn-pill" data-review-ok data-action="ok-' + it.id + '">确认无误</button>' : '') +
            '</div>' +
          '</div>'
        );
      };

      const blockReason = pendingReviews.length > 0
        ? pendingReviews.map(function (x) { return x.name; }).join('、') + '尚未确认名称与品类'
        : '请先核对订单总额并勾选确认框';

      const view =
        '<header class="sub-header">' +
          '<a href="#Main" data-go="Main" class="icon-btn" aria-label="返回冰箱">' + I.icon('chevronLeft', { size: 22, stroke: 2 }) + '</a>' +
          '<h1 class="sub-header-title">预录入复核</h1>' +
          '<span class="badge badge-fresh">' + esc(pe.sourceLabel) + '</span>' +
        '</header>' +
        '<main class="screen-scroll" id="main">' +
          '<p style="font-size:var(--text-micro);color:var(--text-secondary)">' +
            (pe.filteredCount > 0 ? '已自动过滤 ' + pe.filteredCount + ' 条优惠、运费或找零行；' : '') +
            '切换右侧开关即可分流：食材入冰箱记食品账，日用仅记日用账。' +
          '</p>' +
          reconBlock +
          '<section class="section-stack" aria-label="商品分类核对">' +
            '<div class="section-heading-row">' +
              '<h2 class="section-heading tabular">商品分流 · ' + pe.items.length + '&nbsp;项</h2>' +
              '<span class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">食材 ' + foods.length + ' · 日用 ' + nons.length + '</span>' +
            '</div>' +
            '<div class="surface-elevated" style="overflow:hidden">' +
              pe.items.map(renderTriageRow).join('') +
            '</div>' +
          '</section>' +
        '</main>' +
        '<div class="bottom-bar">' +
          (blocked ? '<p id="pe-block-reason" data-live style="font-size:var(--text-micro);color:var(--near-fg);text-align:center;font-weight:500">' + esc(blockReason) + '</p>' : '') +
          '<button type="button" class="btn btn-lg btn-primary btn-pill" style="width:100%" data-action="confirmBatch"' + (blocked ? ' aria-describedby="pe-block-reason"' : '') + '>确认入库并记账</button>' +
        '</div>';

      let overlay = '';
      if (pe.done && pe.lastConfirm) {
        const c = pe.lastConfirm;
        overlay =
          '<div class="overlay-backdrop is-center">' +
            '<div class="dialog-panel" role="dialog" aria-modal="true" aria-labelledby="pe-done-title">' +
              '<span style="color:var(--accent-text)">' + I.icon('checkCircle', { size: 46, stroke: 1.8 }) + '</span>' +
              '<h2 id="pe-done-title" style="font-size:1.125rem;font-weight:700" class="tabular">已入库 ' + c.foodCount + '&nbsp;项食材，同步记账 ' + c.nonCount + '&nbsp;项日用品</h2>' +
              '<p class="tabular" style="font-size:var(--text-caption);color:var(--text-secondary)">12 月食品支出 +¥' + c.foodSum + '，日用支出 +¥' + c.nonSum + '</p>' +
              '<a href="#Main" data-go="Main" class="btn btn-lg btn-primary btn-pill" style="width:100%;margin-top:6px" data-autofocus>回到我的冰箱</a>' +
              '<button type="button" class="btn btn-ghost" style="width:100%" data-close data-action="closeDone">留在本页</button>' +
            '</div>' +
          '</div>';
      }

      const actions = {
        toggleTotal: function () { Store.toggleTotalChecked(); },
        closeDone: function () { Store.closePreEntryDone(); },
        confirmBatch: function () {
          if (!blocked) { Store.confirmPreEntry(); return; }
          const t = document.querySelector(pendingReviews.length > 0 ? '#phone [data-review-ok]' : '#phone [data-total-check]');
          if (t) { t.scrollIntoView({ block: 'center' }); t.focus(); }
          Store.toast(blockReason);
        }
      };

      pe.items.forEach(function (it) {
        actions['setFood-' + it.id] = function () {
          if (it.type !== 'FOOD') Store.togglePreEntryType(it.id);
        };
        actions['setNon-' + it.id] = function () {
          if (it.type !== 'NON_FOOD') Store.togglePreEntryType(it.id);
        };
        actions['ok-' + it.id] = function () { Store.approvePreEntryItem(it.id); };
      });

      return { view: view, overlay: overlay, actions: actions };
    }
  };
})(window);
