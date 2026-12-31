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
      const difference = Math.abs(Math.round(sum * 100) - Math.round(pe.orderTotal * 100));
      const showDeviation = pe.orderTotal != null && difference * 20 > Math.round(pe.orderTotal * 100);
      const devPct = pe.orderTotal > 0 ? (difference / pe.orderTotal).toFixed(1) + '%' : '—';
      const missingDate = !pe.purchaseDate && pe.items.length > 0;
      const pendingReviews = pe.items.filter(function (x) { return x.review; });
      const blocked = missingDate || pendingReviews.length > 0 || (showDeviation && !pe.totalChecked);

      const reconBlock = showDeviation
        ? '<section class="callout callout-near" style="flex-direction:column;gap:8px" aria-label="总额核对">' +
            '<div class="recon-strip" style="width:100%;border-bottom-color:oklch(0.6 0.08 75 / 0.25)">' +
              '<div><span style="font-size:0.6875rem;opacity:0.8;display:block">明细合计</span><strong class="tabular" style="font-size:var(--text-ui)">¥' + sum.toFixed(2) + '</strong></div>' +
              '<div><span style="font-size:0.6875rem;opacity:0.8;display:block">订单实付</span><strong class="tabular" style="font-size:var(--text-ui)">¥' + pe.orderTotal.toFixed(2) + '</strong></div>' +
              '<div style="text-align:end"><span style="font-size:0.6875rem;opacity:0.8;display:block">偏差</span><strong class="tabular" style="font-size:var(--text-ui)">' + devPct + '</strong></div>' +
            '</div>' +
            '<label style="display:flex;align-items:center;gap:10px;min-height:40px;cursor:pointer;font-size:var(--text-caption);font-weight:500">' +
              '<input type="checkbox" style="width:18px;height:18px;accent-color:var(--cta-bg)" data-total-check' + (pe.totalChecked ? ' checked' : '') + ' data-change="toggleTotal">' +
              '<span>已核对总额与明细差额</span>' +
            '</label>' +
          '</section>'
        : '';

      const renderTriageRow = function (it) {
        const isFood = it.type === 'FOOD';
        const due = isFood && (it.expireDate || Store.expiryDate(pe.purchaseDate, it.shelfDays));
        const detail = isFood ? it.meta + (due ? ' · ' + due.slice(5) + ' 到期' : '') : '日用品 · 仅记账';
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
              '<span class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary);flex:1;min-width:0">' + it.qty + '&nbsp;' + esc(it.unit) + ' · ' + esc(detail) + '</span>' +
              '<div style="display:flex;gap:5px;flex:none">' +
                '<button type="button" class="btn btn-outline btn-sm btn-pill" style="min-height:28px;padding:0 9px;font-size:var(--text-micro)" data-action="edit-' + it.id + '">编辑</button>' +
                '<button type="button" class="btn btn-danger-soft btn-sm btn-pill" style="min-height:28px;padding:0 9px;font-size:var(--text-micro)" data-action="del-' + it.id + '">删除</button>' +
                (it.review ? '<button type="button" class="btn btn-primary btn-sm btn-pill" style="min-height:28px;padding:0 10px;font-size:var(--text-micro)" data-review-ok data-action="ok-' + it.id + '">确认无误</button>' : '') +
              '</div>' +
            '</div>' +
          '</div>'
        );
      };

      const blockReason = missingDate ? '请在任一保留项中补填全批购买日' : pendingReviews.length > 0
        ? pendingReviews.map(function (x) { return x.name; }).join('、') + '待复核'
        : '请先核对订单总额并勾选确认框';

      const view =
        '<header class="sub-header">' +
          '<a href="#Main" data-go="Main" class="icon-btn" aria-label="返回冰箱">' + I.icon('chevronLeft', { size: 22, stroke: 2 }) + '</a>' +
          '<h1 class="sub-header-title">预录入复核</h1>' +
          '<span class="badge badge-fresh">' + esc(pe.sourceLabel) + '</span>' +
        '</header>' +
        '<main class="screen-scroll" id="main">' +
          '<p class="tabular" style="font-size:var(--text-caption);color:var(--text-secondary)">购买日 ' +
            '<strong>' + esc(pe.purchaseDate || (missingDate ? '待补填' : '—')) + '</strong>' +
            (pe.filteredCount ? ' · 已过滤 ' + pe.filteredCount + ' 条无效行' : '') +
          '</p>' +
          (pe.lastConfirm ? '' : reconBlock) +
          '<section class="section-stack" aria-label="商品分类核对">' +
            '<div class="section-heading-row">' +
              '<h2 class="section-heading tabular">商品分流 · ' + pe.items.length + '&nbsp;项</h2>' +
              '<span class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">食材 ' + foods.length + ' · 日用 ' + nons.length + '</span>' +
            '</div>' +
            '<fieldset class="surface-elevated" style="overflow:hidden;min-width:0;margin:0;padding:0;border:0"' + (pe.lastConfirm ? ' disabled' : '') + '>' +
              pe.items.map(renderTriageRow).join('') +
            '</fieldset>' +
          '</section>' +
        '</main>' +
        '<div class="bottom-bar">' +
          (blocked ? '<p id="pe-block-reason" data-live style="font-size:var(--text-micro);color:var(--near-fg);text-align:center;font-weight:500">' + esc(blockReason) + '</p>' : '') +
          '<button type="button" class="btn btn-lg btn-primary btn-pill" style="width:100%" data-action="confirmBatch"' + (blocked ? ' aria-describedby="pe-block-reason"' : '') + '>' + (pe.lastConfirm ? '查看确认结果' : '确认入库并记账') + '</button>' +
        '</div>';

      let overlay = '';
      const editingItem = pe.items.find(function (x) { return x.id === pe.editingId; });
      if (editingItem) {
        const isFood = editingItem.type === 'FOOD';
        const due = editingItem.expireDate || Store.expiryDate(pe.purchaseDate, editingItem.shelfDays);
        const catOpts = Store.CATEGORIES.map(function (c) {
          return '<option value="' + c.code + '"' + (editingItem.cat === c.code ? ' selected' : '') + '>' + c.label + '</option>';
        }).join('');
        overlay =
          '<div class="overlay-backdrop">' +
            '<button type="button" class="overlay-dismiss" data-close aria-label="关闭编辑窗口" data-action="closeEdit"></button>' +
            '<form class="sheet-panel" role="dialog" aria-modal="true" aria-labelledby="pe-edit-title" data-submit="saveEdit">' +
              '<div class="sheet-grabber" aria-hidden="true"></div>' +
              '<div style="display:flex;align-items:center;justify-content:space-between">' +
                '<h2 id="pe-edit-title" style="font-size:1.125rem;font-weight:700">核对并修改条目</h2>' +
                '<button type="button" class="icon-btn" aria-label="关闭" data-close data-action="closeEdit">' + I.icon('x', { size: 18, stroke: 2 }) + '</button>' +
              '</div>' +
              '<div class="surface-inset" style="overflow:hidden">' +
                '<label class="form-row"><span class="form-row-label">名称</span><input class="form-row-input" type="text" name="name" value="' + esc(editingItem.name) + '" data-autofocus required></label>' +
                (missingDate ? '<label class="form-row"><span class="form-row-label">全批购买日</span><input class="form-row-input tabular" type="date" name="purchaseDate" max="' + Store.TODAY + '" data-change="completeDate" required></label>' : '') +
                (isFood ? '<label class="form-row"><span class="form-row-label">品类</span><span class="select-wrap"><select class="form-select" name="cat">' + catOpts + '</select><span class="select-chevron">' + I.icon('chevronDown', { size: 15, stroke: 2 }) + '</span></span></label>' : '') +
                '<label class="form-row"><span class="form-row-label">数量</span><input class="form-row-input tabular" type="text" inputmode="decimal" name="qty" value="' + esc(editingItem.qty) + '"><span style="font-size:var(--text-caption);color:var(--text-secondary)">' + esc(editingItem.unit) + '</span></label>' +
                '<label class="form-row"><span class="form-row-label">金额</span><input class="form-row-input tabular" type="text" inputmode="decimal" name="price" value="' + editingItem.price.toFixed(2) + '"><span style="font-size:var(--text-caption);color:var(--text-secondary)">元</span></label>' +
                (isFood ? '<label class="form-row"><span class="form-row-label">温区</span><span class="select-wrap"><select class="form-select" name="zone">' +
                  '<option value="FRIDGE"' + (editingItem.zone === 'FRIDGE' ? ' selected' : '') + '>冷藏</option>' +
                  '<option value="FREEZER"' + (editingItem.zone === 'FREEZER' ? ' selected' : '') + '>冷冻</option>' +
                  '<option value="AMBIENT"' + (editingItem.zone === 'AMBIENT' ? ' selected' : '') + '>常温</option>' +
                '</select><span class="select-chevron">' + I.icon('chevronDown', { size: 15, stroke: 2 }) + '</span></span></label>' +
                '<label class="form-row"><span class="form-row-label">过期日</span><input class="form-row-input tabular" type="date" name="expireDate" value="' + esc(due) + '" min="' + Store.expiryDate(pe.purchaseDate, 1) + '" required></label>' : '') +
              '</div>' +
              '<button type="submit" class="btn btn-lg btn-primary btn-pill" style="width:100%">保存并标记已复核</button>' +
            '</form>' +
          '</div>';
      } else if (pe.done && pe.lastConfirm) {
        const c = pe.lastConfirm;
        overlay =
          '<div class="overlay-backdrop is-center">' +
            '<div class="dialog-panel" role="dialog" aria-modal="true" aria-labelledby="pe-done-title">' +
              '<span style="color:var(--accent-text)">' + I.icon('checkCircle', { size: 46, stroke: 1.8 }) + '</span>' +
              '<h2 id="pe-done-title" style="font-size:1.125rem;font-weight:700" class="tabular">已入库 ' + c.foodCount + '&nbsp;项食材，已确认 ' + c.nonCount + '&nbsp;项日用品</h2>' +
              '<p class="tabular" style="font-size:var(--text-caption);color:var(--text-secondary)">' + (pe.purchaseDate ? Number(pe.purchaseDate.slice(5, 7)) + ' 月' : '') + '食品支出 +¥' + c.foodSum + '，日用支出 +¥' + c.nonSum + '</p>' +
              '<a href="#Main" data-go="Main" class="btn btn-lg btn-primary btn-pill" style="width:100%;margin-top:6px" data-autofocus>回到我的冰箱</a>' +
              '<a href="#AiChef" data-go="AiChef" class="btn btn-outline btn-pill" style="width:100%">用刚入库的菜去 AI 配菜</a>' +
              '<button type="button" class="btn btn-ghost" style="width:100%" data-close data-action="closeDone">留在本页</button>' +
            '</div>' +
          '</div>';
      }

      const actions = {
        toggleTotal: function () { Store.toggleTotalChecked(); },
        closeDone: function () { Store.closePreEntryDone(); },
        closeEdit: function () { pe.editingId = null; FC.App.render(false); },
        completeDate: function (input) {
          const due = input.form.elements.expireDate;
          if (!due) return;
          due.min = Store.expiryDate(input.value, 1);
          if (due.value === due.defaultValue) {
            due.defaultValue = Store.expiryDate(input.value, editingItem.shelfDays);
            due.value = due.defaultValue;
          }
        },
        saveEdit: function (form) {
          Store.savePreEntryEdit(editingItem.id, Object.fromEntries(new FormData(form)));
        },
        confirmBatch: function () {
          if (missingDate) {
            pe.editingId = pe.items[0].id;
            FC.App.render(false);
            document.querySelector('[name="purchaseDate"]').focus();
            return;
          }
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
        actions['edit-' + it.id] = function () { pe.editingId = it.id; FC.App.render(false); };
        actions['del-' + it.id] = function () { Store.deletePreEntryItem(it.id); };
      });

      const demos = pe.source === 'GROCERY_ORDER' && !pe.lastConfirm && pe.purchaseDate
        ? [{ action: 'undated', label: '单据缺少购买日' }] : [];
      actions.undated = function () {
        pe.purchaseDate = null;
        pe.items.forEach(function (item) {
          if (item.type === 'FOOD' && !item.expireDate) item.review = true;
        });
        FC.App.render(false);
      };
      return { view: view, overlay: overlay, actions: actions, demos: demos };
    }
  };
})(window);
