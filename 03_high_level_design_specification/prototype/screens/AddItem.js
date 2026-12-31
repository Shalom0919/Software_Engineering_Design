/* ==========================================================================
   mp03_add_item — 极简入库录入与耗速对比卡 (UC-04)
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const esc = FC.esc;

  const ZONE_INFO = {
    FRIDGE: { label: '冷藏舱', temp: '4°C', days: 7 },
    FREEZER: { label: '冷冻舱', temp: '-18°C', days: null },
    AMBIENT: { label: '常温柜', temp: '22°C', days: null }
  };

  FC.Screens.AddItem = {
    render: function (st, Store) {
      const f = st.addItem;
      const milk = function () { return f.name.trim() === '牛奶'; };
      const suggested = function () {
        return milk() ? Store.expiryDate(f.buyDate, ZONE_INFO[f.zone].days) : '';
      };

      function estimate() {
        const days = Store.daysUntil(f.dueDate);
        const ml = f.unit === '升' ? Number(f.qty) * 1000 : f.unit === '毫升' ? Number(f.qty) : 0;
        const duration = milk() && ml > 0 ? Math.ceil(ml / (250 * st.user.people)) : null;
        const warn = days < 0 || (duration && duration > days);
        let tip = '请选择过期日';
        if (f.dueDate && f.dueDate <= f.buyDate) tip = '过期日须晚于购买日';
        else if (days < 0) tip = '已过期 ' + (-days) + ' 天，请核对日期';
        else if (f.dueDate) {
          tip = '还剩 ' + days + ' 天。';
          tip += duration ? st.user.people + ' 人预计 ' + duration + ' 天喝完。' + (warn ? '建议下次少买一些。' : '')
            : '缺少可换算的耗速参考。';
        }
        return '<div class="callout ' + (warn ? 'callout-near' : 'callout-fresh') + '" role="note" style="flex-direction:column;gap:8px">' +
          '<div style="display:flex;align-items:center;gap:8px">' + I.icon('clock', { size: 17, stroke: 2 }) +
          '<span class="callout-title">个人耗速对比</span></div><p class="callout-body" data-live>' + tip + '</p></div>';
      }

      function setZone(zone) {
        f.zone = zone;
        f.dueDate = suggested();
        FC.App.render(false);
      }

      const catOptions = Store.CATEGORIES.map(function (c) {
        return '<option value="' + c.code + '"' + (f.cat === c.code ? ' selected' : '') + '>' + c.label + '</option>';
      }).join('');

      const unitOptions = ['盒', '克', '千克', '斤', '毫升', '升', '个', '颗', '把', '瓶', '袋', '包'].map(function (u) {
        return '<option value="' + u + '"' + (f.unit === u ? ' selected' : '') + '>' + u + '</option>';
      }).join('');

      const zoneCards = ['FRIDGE', 'FREEZER', 'AMBIENT'].map(function (zk) {
        const info = ZONE_INFO[zk];
        const on = f.zone === zk;
        return (
          '<button type="button" class="zone-pod-btn" role="radio" aria-checked="' + (on ? 'true' : 'false') + '" data-action="zone-' + zk + '">' +
            '<span class="tabular" style="font-size:0.6875rem;opacity:0.78">' + info.temp + '</span>' +
            '<span>' + info.label + '</span>' +
          '</button>'
        );
      }).join('');

      const errHtml = f.error
        ? '<p id="add-form-err" class="field-error" data-live>' + I.icon('alert', { size: 16, stroke: 2 }) + '<span>' + esc(f.error) + '</span></p>'
        : '';

      const view =
        '<header class="sub-header">' +
          '<a href="#Main" data-go="Main" class="icon-btn" aria-label="返回冰箱">' + I.icon('chevronLeft', { size: 22, stroke: 2 }) + '</a>' +
          '<h1 class="sub-header-title">手动入库</h1>' +
          '<button type="button" class="header-pill-link" data-action="scanFill">' +
            I.icon('barcode', { size: 15, stroke: 2 }) +
            '<span>扫码填入</span>' +
          '</button>' +
        '</header>' +
        '<form id="add-item-form" data-submit="submitAdd" data-input="updateForm" style="flex:1;min-height:0;display:flex;flex-direction:column" novalidate>' +
          '<main class="screen-scroll" id="main">' +
            errHtml +
            '<div>' +
              '<label class="form-label" for="add-name">食材名称</label>' +
              '<input id="add-name" class="hero-name-input" type="text" name="name" maxlength="20" placeholder="输入食材名称，如牛奶" value="' + esc(f.name) + '"' + (f.error ? ' aria-invalid="true" aria-describedby="add-form-err"' : '') + '>' +
            '</div>' +

            '<section class="surface-inset" style="overflow:hidden" aria-label="规格与金额">' +
              '<label class="form-row">' +
                '<span class="form-row-label">品类</span>' +
                '<span class="select-wrap">' +
                  '<select class="form-select" name="cat">' + catOptions + '</select>' +
                  '<span class="select-chevron">' + I.icon('chevronDown', { size: 16, stroke: 2 }) + '</span>' +
                '</span>' +
              '</label>' +
              '<div class="form-row">' +
                '<label class="form-row-label" for="add-qty">数量</label>' +
                '<input id="add-qty" class="form-row-input tabular" type="text" inputmode="decimal" name="qty" value="' + esc(f.qty) + '" placeholder="1">' +
                '<span class="select-wrap" style="flex:0 0 64px">' +
                  '<select class="form-select" name="unit" aria-label="数量单位">' + unitOptions + '</select>' +
                  '<span class="select-chevron">' + I.icon('chevronDown', { size: 14, stroke: 2 }) + '</span>' +
                '</span>' +
              '</div>' +
              '<label class="form-row">' +
                '<span class="form-row-label">购买金额</span>' +
                '<input class="form-row-input tabular" type="text" inputmode="decimal" name="price" value="' + esc(f.price) + '" placeholder="选填，如 12.80">' +
                '<span style="font-size:var(--text-ui);color:var(--text-secondary)">元</span>' +
              '</label>' +
            '</section>' +

            '<section class="section-stack" aria-label="存放温区">' +
              '<h2 class="section-heading">存放温区</h2>' +
              '<div class="zone-grid-3" role="radiogroup" aria-label="选择存放温区">' + zoneCards + '</div>' +
            '</section>' +

            '<section class="section-stack" aria-label="保质期推算">' +
              '<div class="date-pair-grid">' +
                '<label class="date-tile">' +
                  '<span style="font-size:var(--text-micro);color:var(--text-secondary)">购买日期</span>' +
                  '<input class="tabular" type="date" name="buyDate" value="' + esc(f.buyDate) + '" max="' + Store.TODAY + '">' +
                '</label>' +
                '<label class="date-tile">' +
                  '<span style="font-size:var(--text-micro);color:var(--text-secondary)">过期日期</span>' +
                  '<input class="tabular" type="date" name="dueDate" value="' + esc(f.dueDate) + '" min="' + Store.expiryDate(f.buyDate, 1) + '" aria-describedby="due-hint">' +
                '</label>' +
              '</div>' +
              '<p id="due-hint" style="font-size:var(--text-micro);color:var(--text-secondary)">今天是 12 月 3 日，过期日可手动调整。</p>' +
            '</section>' +

            '<div data-live-target="estimate">' + estimate() + '</div>' +
          '</main>' +

          '<div class="bottom-bar">' +
            '<button type="submit" class="btn btn-lg btn-primary btn-pill" style="width:100%">确认入库</button>' +
          '</div>' +
        '</form>';

      return {
        view: view,
        actions: {
          'zone-FRIDGE': function () { setZone('FRIDGE'); },
          'zone-FREEZER': function () { setZone('FREEZER'); },
          'zone-AMBIENT': function () { setZone('AMBIENT'); },
          updateForm: function (form, e) {
            f[e.target.name] = e.target.value;
            if (e.target.name === 'buyDate' || e.target.name === 'name') {
              f.dueDate = suggested();
              form.elements.dueDate.value = f.dueDate;
              form.elements.dueDate.min = Store.expiryDate(f.buyDate, 1);
            }
            FC.App.patchFragment('estimate', estimate());
          },
          scanFill: function () { Store.fillScanSample(); },
          submitAdd: function (form) {
            Object.assign(f, Object.fromEntries(new FormData(form)));
            const ok = Store.submitAddItem(f);
            if (!ok) {
              const firstInvalid = form.querySelector('[aria-invalid="true"]') || form.querySelector('[name="name"]');
              if (firstInvalid) firstInvalid.focus();
            }
          }
        }
      };
    }
  };
})(window);
