/* ==========================================================================
   mp03_add_item — 极简入库录入与耗速对比卡 (UC-04)
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const esc = FC.esc;

  const ZONE_INFO = {
    FRIDGE: {
      label: '冷藏舱', temp: '4°C', icon: 'thermometer',
      hint: '按“巴氏鲜奶”冷藏默认保质期 7 天推算',
      tip: '当前 2 人在家，预计需 9 天喝完（超出保质期 2 天），建议优先放显眼层。',
      shelfDays: 7, estDays: 9
    },
    FREEZER: {
      label: '冷冻舱', temp: '-18°C', icon: 'snowflake',
      hint: '冷冻按 30 天推算（距到期 7 天起预警）',
      tip: '冷冻保存保质期充裕，预计可在到期前从容用完。',
      shelfDays: 30, estDays: 9
    },
    AMBIENT: {
      label: '常温柜', temp: '22°C', icon: 'sun',
      hint: '缺少常温保质期参考，请手动确认日期',
      tip: '巴氏鲜奶不建议常温放置，入库后将立即标为“临期”。',
      shelfDays: 1, estDays: 9
    }
  };

  FC.Screens.AddItem = {
    render: function (st, Store) {
      const f = st.addItem;
      const zMeta = ZONE_INFO[f.zone] || ZONE_INFO.FRIDGE;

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
        '<form id="add-item-form" data-submit="submitAdd" style="flex:1;min-height:0;display:flex;flex-direction:column" novalidate>' +
          '<main class="screen-scroll" id="main">' +
            errHtml +
            '<div>' +
              '<label class="form-label" for="add-name">食材名称</label>' +
              '<input id="add-name" class="hero-name-input" type="text" name="name" maxlength="20" placeholder="输入食材名称，如：巴氏鲜奶" value="' + esc(f.name) + '"' + (f.error ? ' aria-invalid="true" aria-describedby="add-form-err"' : '') + '>' +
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
                  '<input class="tabular" type="date" name="buyDate" value="' + esc(f.buyDate) + '" max="2026-12-03">' +
                '</label>' +
                '<label class="date-tile">' +
                  '<span style="font-size:var(--text-micro);color:var(--text-secondary)">过期日期</span>' +
                  '<input class="tabular" type="date" name="dueDate" value="' + esc(f.dueDate) + '" min="2026-12-03" aria-describedby="due-hint">' +
                '</label>' +
              '</div>' +
              '<p id="due-hint" style="font-size:var(--text-micro);color:var(--text-secondary)">' + zMeta.hint + '</p>' +
            '</section>' +

            '<div class="callout ' + (zMeta.estDays > zMeta.shelfDays ? 'callout-near' : 'callout-fresh') + '" role="note" style="flex-direction:column;gap:8px">' +
              '<div style="display:flex;align-items:center;gap:8px">' +
                I.icon('clock', { size: 17, stroke: 2 }) +
                '<span class="callout-title">个人耗速对比</span>' +
              '</div>' +
              '<p class="callout-body">' + zMeta.tip + '</p>' +
            '</div>' +
          '</main>' +

          '<div class="bottom-bar">' +
            '<button type="submit" class="btn btn-lg btn-primary btn-pill" style="width:100%">确认入库</button>' +
          '</div>' +
        '</form>';

      return {
        view: view,
        actions: {
          'zone-FRIDGE': function () { Store.setAddZone('FRIDGE'); },
          'zone-FREEZER': function () { Store.setAddZone('FREEZER'); },
          'zone-AMBIENT': function () { Store.setAddZone('AMBIENT'); },
          scanFill: function () { Store.fillScanSample(); },
          submitAdd: function (form) {
            const fields = {
              name: form.querySelector('[name="name"]').value,
              cat: form.querySelector('[name="cat"]').value,
              qty: form.querySelector('[name="qty"]').value,
              unit: form.querySelector('[name="unit"]').value,
              price: form.querySelector('[name="price"]').value,
              buyDate: form.querySelector('[name="buyDate"]').value,
              dueDate: form.querySelector('[name="dueDate"]').value
            };
            st.addItem.name = fields.name;
            st.addItem.cat = fields.cat;
            st.addItem.qty = fields.qty;
            st.addItem.unit = fields.unit;
            st.addItem.price = fields.price;
            st.addItem.buyDate = fields.buyDate;
            st.addItem.dueDate = fields.dueDate;
            const ok = Store.submitAddItem(fields);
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
