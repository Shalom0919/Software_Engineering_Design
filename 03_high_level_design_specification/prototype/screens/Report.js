/* ==========================================================================
   mp11_report — Apple Health 质感月度报告、圆环仪表与减量建议 (UC-10, U7, U22)
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const esc = FC.esc;

  function renderGauge(score) {
    const r = 35;
    const c = 2 * Math.PI * r;
    const pct = Math.max(0, Math.min(100, score)) / 100;
    const dash = (pct * c).toFixed(1);
    return (
      '<div class="gauge-wrap" aria-hidden="true">' +
        '<svg width="84" height="84" viewBox="0 0 84 84">' +
          '<circle cx="42" cy="42" r="' + r + '" fill="none" stroke="currentColor" stroke-opacity="0.16" stroke-width="7"/>' +
          '<circle cx="42" cy="42" r="' + r + '" fill="none" stroke="var(--fresh-dot)" stroke-width="7" stroke-linecap="round" stroke-dasharray="' + dash + ' ' + c.toFixed(1) + '" transform="rotate(-90 42 42)"/>' +
        '</svg>' +
        '<div class="gauge-center">' +
          '<span class="tabular" style="font-size:1.375rem;font-weight:700">' + score.toFixed(1) + '</span>' +
          '<span style="font-size:0.6875rem;opacity:0.70">/ 100</span>' +
        '</div>' +
      '</div>'
    );
  }

  FC.Screens.Report = {
    render: function (st, Store) {
      const rpt = st.report;
      const isNov = rpt.month === 'NOV';
      const inMonth = function (row) { return row.date.startsWith(isNov ? '2026-11-' : '2026-12-'); };
      let d;
      if (isNov) {
        d = rpt.nov;
      } else {
        const dec = rpt.dec;
        const tot = dec.foodSpend + dec.nonFoodSpend;
        const fShare = tot > 0 ? (dec.foodSpend / tot * 100).toFixed(1) + '%' : '0.0%';
        const wShare = dec.foodSpend > 0 ? (dec.wasteSpend / dec.foodSpend * 100).toFixed(1) + '%' : '0.0%';
        d = {
          title: dec.title,
          note: dec.note,
          score: dec.score,
          onTimePct: dec.onTimePct,
          rescuePct: dec.rescuePct,
          totalSpend: tot,
          foodSpend: dec.foodSpend,
          foodShare: fShare,
          nonFoodSpend: dec.nonFoodSpend,
          wasteSpend: dec.wasteSpend,
          wasteShare: wShare,
          cats: dec.cats
        };
      }

      const catsHtml = d.cats.map(function (c) {
        const over = c.pct > 20;
        const barW = Math.min(100, c.pct * 2.5);
        return (
          '<button type="button" class="waste-row" data-action="drillCat-' + c.code + '">' +
            '<span style="font-weight:500">' + esc(c.name) + '</span>' +
            '<div class="waste-track">' +
              '<div class="waste-fill" style="width:' + barW + '%;background:' + (over ? 'var(--urgent-dot)' : 'var(--fresh-dot)') + '"></div>' +
              '<div class="waste-threshold" title="20% 减量建议阈值线"></div>' +
            '</div>' +
            '<span class="tabular" style="text-align:end;font-weight:' + (over ? '700' : '500') + ';color:' + (over ? 'var(--danger-text)' : 'var(--text-secondary)') + '">' + c.pct + '%</span>' +
          '</button>'
        );
      }).join('');

      const advices = [rpt.advices.VEG, rpt.advices.DAIRY];
      const adviceHtml = isNov
        ? advices.map(function (a) {
            const pending = a.status === 'SUGGESTED';
            return (
              '<div class="surface-inset" style="padding:12px 14px;border-radius:16px;display:flex;align-items:center;gap:10px">' +
                '<div style="flex:1;min-width:0">' +
                  '<p style="font-size:var(--text-ui);font-weight:600">' + esc(a.catName) + '：下月少买 2 成</p>' +
                  '<p style="font-size:var(--text-micro);color:var(--text-secondary)">' + esc(a.reason) + '</p>' +
                '</div>' +
                (pending
                  ? '<button type="button" class="btn btn-outline btn-sm btn-pill" data-action="ign-' + a.catCode + '">忽略</button>' +
                    '<button type="button" class="btn btn-primary btn-sm btn-pill" data-action="app-' + a.catCode + '">确认应用</button>'
                  : '<span class="badge ' + (a.status === 'APPLIED' ? 'badge-fresh' : 'badge-overdue') + '">' +
                      (a.status === 'APPLIED' ? '已应用' : '已忽略') +
                    '</span>') +
              '</div>'
            );
          }).join('')
        : '<p style="font-size:var(--text-caption);color:var(--text-secondary)">12 月尚未结束，次月少买建议将于 1 月 1 日 02:00 归档时生成。</p>';

      const view =
        '<header class="sub-header">' +
          '<a href="#Me" data-go="Me" class="icon-btn" aria-label="返回我的">' + I.icon('chevronLeft', { size: 22, stroke: 2 }) + '</a>' +
          '<h1 class="sub-header-title">月度消费与损耗报告</h1>' +
        '</header>' +

        '<main class="screen-scroll" id="main">' +
          '<div class="seg-track" role="tablist" aria-label="切换报告月份">' +
            '<button type="button" class="seg-btn" role="tab" id="tab-nov" aria-controls="rpt-panel" aria-selected="' + (isNov ? 'true' : 'false') + '" data-action="toNov">11 月 · 已归档</button>' +
            '<button type="button" class="seg-btn" role="tab" id="tab-dec" aria-controls="rpt-panel" aria-selected="' + (!isNov ? 'true' : 'false') + '" data-action="toDec">12 月 · 实时</button>' +
          '</div>' +

          '<div role="tabpanel" id="rpt-panel" aria-labelledby="' + (isNov ? 'tab-nov' : 'tab-dec') + '" class="section-stack" style="gap:18px">' +
            '<p style="font-size:var(--text-micro);color:var(--text-secondary)">' + esc(d.note) + '</p>' +

            '<section class="report-obsidian-hero" aria-label="居家管理综合得分">' +
              '<div style="flex:1;min-width:0">' +
                '<p style="font-size:var(--text-micro);opacity:0.75">居家管理综合得分</p>' +
                '<p style="font-size:1.1875rem;font-weight:700;margin-top:2px">' + (d.score >= 85 ? '表现优异' : '仍有节余空间') + '</p>' +
                '<p class="tabular" style="font-size:var(--text-micro);opacity:0.82;margin-top:6px">' +
                  '按时吃完&nbsp;' + d.onTimePct + ' · 临期救回&nbsp;' + d.rescuePct +
                '</p>' +
              '</div>' +
              renderGauge(d.score) +
            '</section>' +

            '<section class="kpi-grid" aria-label="收支与损耗指标">' +
              '<button type="button" class="kpi-tile" data-action="openDaily">' +
                '<span style="font-size:var(--text-micro);color:var(--text-secondary)">家庭总花销（按日明细 ›）</span>' +
                '<strong class="tabular" style="font-size:1.125rem;font-weight:700">¥' + d.totalSpend.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + '</strong>' +
              '</button>' +
              '<div class="kpi-tile">' +
                '<span style="font-size:var(--text-micro);color:var(--text-secondary)">入库食品支出</span>' +
                '<strong class="tabular" style="font-size:1.125rem;font-weight:700">¥' + d.foodSpend.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + '</strong>' +
                '<span class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">占比 ' + d.foodShare + '</span>' +
              '</div>' +
              '<button type="button" class="kpi-tile" data-action="openNonFood">' +
                '<span style="font-size:var(--text-micro);color:var(--text-secondary)">日用品支出（看明细 ›）</span>' +
                '<strong class="tabular" style="font-size:1.125rem;font-weight:700">¥' + d.nonFoodSpend.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + '</strong>' +
              '</button>' +
              '<div class="kpi-tile">' +
                '<span style="font-size:var(--text-micro);color:var(--text-secondary)">过期浪费金额</span>' +
                '<strong class="tabular" style="font-size:1.125rem;font-weight:700;color:var(--danger-text)">¥' + d.wasteSpend.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + '</strong>' +
                '<span class="tabular" style="font-size:var(--text-micro);color:var(--danger-text)">占食品支出 ' + d.wasteShare + '</span>' +
              '</div>' +
            '</section>' +

            '<p style="font-size:var(--text-micro);color:var(--text-secondary);margin-top:-10px">口径说明：金额浪费率按自然月核算；含上月结转过期食材时可能超过 100%（R3）。</p>' +

            '<section class="section-stack" style="gap:10px" aria-label="各品类浪费比例">' +
              '<div class="section-heading-row">' +
                '<h2 class="section-heading" style="color:var(--text-primary)">各品类浪费比例</h2>' +
                '<span style="font-size:var(--text-micro);color:var(--text-secondary)">点击可看明细 · 虚线 20%</span>' +
              '</div>' +
              catsHtml +
            '</section>' +

            '<section class="section-stack" style="gap:10px" aria-label="下月少买建议">' +
              '<h2 class="section-heading" style="color:var(--text-primary)">下月少买建议</h2>' +
              adviceHtml +
            '</section>' +
          '</div>' +
        '</main>';

      let overlay = '';
      if (rpt.drillType === 'DAILY') {
        overlay =
          '<div class="overlay-backdrop">' +
            '<button type="button" class="overlay-dismiss" data-close aria-label="关闭按日明细" data-action="closeDrill"></button>' +
            '<div class="sheet-panel" role="dialog" aria-modal="true" aria-labelledby="rpt-daily-title">' +
              '<div class="sheet-grabber" aria-hidden="true"></div>' +
              '<div style="display:flex;align-items:center;justify-content:space-between"><h2 id="rpt-daily-title" style="font-size:1.125rem;font-weight:700">按日总消费对照（食品 + 日用）</h2><button type="button" class="icon-btn" aria-label="关闭" data-close data-action="closeDrill">' + I.icon('x', { size: 18, stroke: 2 }) + '</button></div>' +
              '<div class="sheet-scroll">' +
                rpt.dailyLedger.filter(inMonth).map(function (row) {
                  return '<div class="surface-inset" style="padding:10px 12px;border-radius:14px;display:flex;justify-content:space-between;align-items:center;gap:8px">' +
                    '<div><p class="tabular" style="font-size:var(--text-ui);font-weight:600">' + esc(row.date) + '</p><p style="font-size:var(--text-micro);color:var(--text-secondary)">' + esc(row.note) + '</p></div>' +
                    '<div class="tabular" style="text-align:end;font-size:var(--text-micro)"><p style="font-weight:700;color:var(--text-primary)">食品 ¥' + row.food.toFixed(2) + '</p><p style="color:var(--text-secondary)">日用 ¥' + row.nonFood.toFixed(2) + '</p></div>' +
                  '</div>';
                }).join('') +
              '</div>' +
            '</div>' +
          '</div>';
      } else if (rpt.drillType === 'NON_FOOD') {
        overlay =
          '<div class="overlay-backdrop">' +
            '<button type="button" class="overlay-dismiss" data-close aria-label="关闭日用品明细" data-action="closeDrill"></button>' +
            '<div class="sheet-panel" role="dialog" aria-modal="true" aria-labelledby="rpt-non-title">' +
              '<div class="sheet-grabber" aria-hidden="true"></div>' +
              '<div style="display:flex;align-items:center;justify-content:space-between"><h2 id="rpt-non-title" style="font-size:1.125rem;font-weight:700">本月购买的日用品</h2><button type="button" class="icon-btn" aria-label="关闭" data-close data-action="closeDrill">' + I.icon('x', { size: 18, stroke: 2 }) + '</button></div>' +
              '<div class="sheet-scroll">' +
                rpt.nonFoodItems.filter(inMonth).map(function (row) {
                  return '<div class="surface-inset" style="padding:10px 12px;border-radius:14px;display:flex;justify-content:space-between;align-items:center">' +
                    '<div><p style="font-size:var(--text-ui);font-weight:600">' + esc(row.name) + '</p><p class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">' + esc(row.date) + ' · ' + esc(row.src) + '</p></div>' +
                    '<strong class="tabular" style="font-size:var(--text-ui)">¥' + row.price.toFixed(2) + '</strong>' +
                  '</div>';
                }).join('') +
              '</div>' +
            '</div>' +
          '</div>';
      } else if (rpt.drillType === 'CAT' && rpt.catDetails[rpt.drillCatCode]) {
        const cd = rpt.catDetails[rpt.drillCatCode];
        overlay =
          '<div class="overlay-backdrop">' +
            '<button type="button" class="overlay-dismiss" data-close aria-label="关闭品类下钻" data-action="closeDrill"></button>' +
            '<div class="sheet-panel" role="dialog" aria-modal="true" aria-labelledby="rpt-cat-title">' +
              '<div class="sheet-grabber" aria-hidden="true"></div>' +
              '<div style="display:flex;align-items:center;justify-content:space-between"><h2 id="rpt-cat-title" style="font-size:1.125rem;font-weight:700">' + esc(cd.name) + '品类损耗明细</h2><button type="button" class="icon-btn" aria-label="关闭" data-close data-action="closeDrill">' + I.icon('x', { size: 18, stroke: 2 }) + '</button></div>' +
              '<div class="kpi-grid">' +
                '<div class="kpi-tile"><span style="font-size:var(--text-micro);color:var(--text-secondary)">本月购入</span><strong class="tabular" style="font-size:1.0625rem">¥' + cd.buy.toFixed(2) + '</strong></div>' +
                '<div class="kpi-tile"><span style="font-size:var(--text-micro);color:var(--text-secondary)">过期折算</span><strong class="tabular" style="font-size:1.0625rem;color:var(--danger-text)">¥' + cd.waste.toFixed(2) + '（' + cd.pct + '%）</strong></div>' +
              '</div>' +
              '<div class="surface-inset" style="padding:12px 14px;border-radius:14px">' +
                '<p style="font-size:var(--text-micro);color:var(--text-secondary);margin-bottom:6px">高频过期单品</p>' +
                '<p style="font-size:var(--text-ui);font-weight:600">' + esc(cd.topItems.join(' · ')) + '</p>' +
              '</div>' +
            '</div>' +
          '</div>';
      }

      const actions = {
        toNov: function () { Store.setReportMonth('NOV'); },
        toDec: function () { Store.setReportMonth('DEC'); },
        openDaily: function () { rpt.drillType = 'DAILY'; FC.App.render(false); },
        openNonFood: function () { rpt.drillType = 'NON_FOOD'; FC.App.render(false); },
        closeDrill: function () { rpt.drillType = null; rpt.drillCatCode = null; FC.App.render(false); }
      };
      ['VEG', 'DAIRY'].forEach(function (code) {
        actions['app-' + code] = function () { Store.setAdviceStatus(code, 'APPLIED'); };
        actions['ign-' + code] = function () { Store.setAdviceStatus(code, 'IGNORED'); };
      });
      d.cats.forEach(function (c) {
        actions['drillCat-' + c.code] = function () { rpt.drillType = 'CAT'; rpt.drillCatCode = c.code; FC.App.render(false); };
      });

      return { view: view, overlay: overlay, actions: actions };
    }
  };
})(window);
