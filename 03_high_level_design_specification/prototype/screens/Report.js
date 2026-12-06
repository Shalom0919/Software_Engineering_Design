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
          '<div class="waste-row">' +
            '<span style="font-weight:500">' + esc(c.name) + '</span>' +
            '<div class="waste-track">' +
              '<div class="waste-fill" style="width:' + barW + '%;background:' + (over ? 'var(--urgent-dot)' : 'var(--fresh-dot)') + '"></div>' +
              '<div class="waste-threshold" title="20% 减量建议阈值线"></div>' +
            '</div>' +
            '<span class="tabular" style="text-align:end;font-weight:' + (over ? '700' : '500') + ';color:' + (over ? 'var(--danger-text)' : 'var(--text-secondary)') + '">' + c.pct + '%</span>' +
          '</div>'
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
              '<div class="kpi-tile">' +
                '<span style="font-size:var(--text-micro);color:var(--text-secondary)">家庭总花销</span>' +
                '<strong class="tabular" style="font-size:1.125rem;font-weight:700">¥' + d.totalSpend.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + '</strong>' +
              '</div>' +
              '<div class="kpi-tile">' +
                '<span style="font-size:var(--text-micro);color:var(--text-secondary)">入库食品支出</span>' +
                '<strong class="tabular" style="font-size:1.125rem;font-weight:700">¥' + d.foodSpend.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + '</strong>' +
                '<span class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">占比 ' + d.foodShare + '</span>' +
              '</div>' +
              '<div class="kpi-tile">' +
                '<span style="font-size:var(--text-micro);color:var(--text-secondary)">日用品支出</span>' +
                '<strong class="tabular" style="font-size:1.125rem;font-weight:700">¥' + d.nonFoodSpend.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + '</strong>' +
              '</div>' +
              '<div class="kpi-tile">' +
                '<span style="font-size:var(--text-micro);color:var(--text-secondary)">过期浪费金额</span>' +
                '<strong class="tabular" style="font-size:1.125rem;font-weight:700;color:var(--danger-text)">¥' + d.wasteSpend.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + '</strong>' +
                '<span class="tabular" style="font-size:var(--text-micro);color:var(--danger-text)">占食品支出 ' + d.wasteShare + '</span>' +
              '</div>' +
            '</section>' +

            '<section class="section-stack" style="gap:10px" aria-label="各品类浪费比例">' +
              '<div class="section-heading-row">' +
                '<h2 class="section-heading" style="color:var(--text-primary)">各品类浪费比例</h2>' +
                '<span style="font-size:var(--text-micro);color:var(--text-secondary)">虚线为 20% 预警线</span>' +
              '</div>' +
              catsHtml +
            '</section>' +

            '<section class="section-stack" style="gap:10px" aria-label="下月少买建议">' +
              '<h2 class="section-heading" style="color:var(--text-primary)">下月少买建议</h2>' +
              adviceHtml +
            '</section>' +
          '</div>' +
        '</main>';

      const actions = {
        toNov: function () { Store.setReportMonth('NOV'); },
        toDec: function () { Store.setReportMonth('DEC'); }
      };
      ['VEG', 'DAIRY'].forEach(function (code) {
        actions['app-' + code] = function () { Store.setAdviceStatus(code, 'APPLIED'); };
        actions['ign-' + code] = function () { Store.setAdviceStatus(code, 'IGNORED'); };
      });

      return { view: view, actions: actions };
    }
  };
})(window);
