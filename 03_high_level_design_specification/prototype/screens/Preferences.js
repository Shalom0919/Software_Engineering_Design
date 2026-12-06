/* ==========================================================================
   mp12_preferences — 居家人数、每日提醒与忌口/过敏原设置 (UC-02)
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const esc = FC.esc;

  const PRESET_ALLERGIES = ['香菜', '花生', '海鲜', '牛奶', '坚果', '芒果', '辣椒', '葱姜蒜'];

  FC.Screens.Preferences = {
    render: function (st, Store) {
      const u = st.user;
      const customAllergies = u.allergies.filter(function (a) { return PRESET_ALLERGIES.indexOf(a) === -1; });

      const presetHtml = PRESET_ALLERGIES.map(function (a) {
        const on = u.allergies.indexOf(a) > -1;
        return '<button type="button" class="pill" aria-pressed="' + (on ? 'true' : 'false') + '" data-action="alg-' + a + '">' + esc(a) + '</button>';
      }).join('') + customAllergies.map(function (a) {
        return '<button type="button" class="pill" aria-pressed="true" data-action="alg-' + a + '">' + esc(a) + ' ×</button>';
      }).join('');

      const view =
        '<header class="sub-header">' +
          '<a href="#Me" data-go="Me" class="icon-btn" aria-label="返回我的">' + I.icon('chevronLeft', { size: 22, stroke: 2 }) + '</a>' +
          '<h1 class="sub-header-title">居家人数与饮食偏好</h1>' +
        '</header>' +

        '<form id="pref-form" data-submit="savePref" style="flex:1;min-height:0;display:flex;flex-direction:column" novalidate>' +
          '<main class="screen-scroll" id="main">' +
            '<section class="section-stack" aria-label="基础资料与提醒">' +
              '<h2 class="section-heading">基础资料</h2>' +
              '<div class="surface-inset" style="overflow:hidden">' +
                '<label class="form-row">' +
                  '<span class="form-row-label">用户昵称</span>' +
                  '<input class="form-row-input" type="text" name="nickname" maxlength="12" value="' + esc(u.nickname) + '" placeholder="2 至 12 字">' +
                '</label>' +
                '<div class="form-row">' +
                  '<span class="form-row-label" style="flex:1">当前居家人数</span>' +
                  '<div class="stepper" style="background:var(--bg-canvas)">' +
                    '<button type="button" class="stepper-btn" aria-label="减少居家人数" data-action="lessP">' + I.icon('minus', { size: 15, stroke: 2 }) + '</button>' +
                    '<span class="stepper-val tabular">' + u.people + '&nbsp;人</span>' +
                    '<button type="button" class="stepper-btn" aria-label="增加居家人数" data-action="moreP">' + I.icon('plus', { size: 15, stroke: 2 }) + '</button>' +
                  '</div>' +
                '</div>' +
                '<label class="form-row">' +
                  '<span class="form-row-label" style="width:auto;white-space:nowrap">每日提醒时间</span>' +
                  '<input class="form-row-input tabular" type="time" name="remindTime" value="' + esc(u.remindTime) + '">' +
                '</label>' +
              '</div>' +
            '</section>' +

            '<section class="section-stack" aria-label="忌口与过敏原">' +
              '<div class="section-heading-row">' +
                '<h2 class="section-heading">忌口与过敏原</h2>' +
                '<span class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">已选 ' + u.allergies.length + ' 项</span>' +
              '</div>' +
              '<div class="surface-inset card-pad section-stack" style="gap:12px">' +
                '<p style="font-size:var(--text-micro);color:var(--text-secondary)">勾选后，本地菜谱匹配与 AI 创意配菜会自动排除相关食材。</p>' +
                '<div style="display:flex;flex-wrap:wrap;gap:8px" role="group" aria-label="选择忌口或过敏原">' + presetHtml + '</div>' +
                '<div style="display:flex;gap:8px;align-items:center">' +
                  '<label for="custom-alg-in" class="sr-only">添加自定义忌口</label>' +
                  '<input id="custom-alg-in" class="text-input" type="text" maxlength="10" placeholder="自定义忌口（1 至 10 字，如：芹菜）" style="min-height:38px;flex:1">' +
                  '<button type="button" class="btn btn-outline btn-sm btn-pill" data-action="addCustomAlg">添加</button>' +
                '</div>' +
              '</div>' +
            '</section>' +

            '<div class="callout callout-fresh" role="note">' +
              I.icon('info', { size: 17, stroke: 2 }) +
              '<p class="callout-body">修改居家人数后，冰箱入库与采购清单的预计消耗天数将立即按新人数实时重算。</p>' +
            '</div>' +
          '</main>' +

          '<div class="bottom-bar">' +
            '<button type="submit" class="btn btn-lg btn-primary btn-pill" style="width:100%">保存偏好设置</button>' +
          '</div>' +
        '</form>';

      const actions = {
        lessP: function () { Store.setPeople(u.people - 1); },
        moreP: function () { Store.setPeople(u.people + 1); },
        addCustomAlg: function () {
          const inp = document.getElementById('custom-alg-in');
          const v = inp ? inp.value.trim() : '';
          if (!v || v.length > 10) { Store.toast('请输入 1 至 10 字的自定义忌口'); return; }
          if (u.allergies.indexOf(v) === -1) u.allergies.push(v);
          FC.App.render(false);
        },
        savePref: function (form) {
          const ok = Store.savePreferences({
            nickname: form.querySelector('[name="nickname"]').value,
            remindTime: form.querySelector('[name="remindTime"]').value,
            allergies: u.allergies.slice()
          });
          if (ok) FC.App.go('Me', true);
        }
      };

      PRESET_ALLERGIES.concat(customAllergies).forEach(function (a) {
        actions['alg-' + a] = function () {
          const idx = u.allergies.indexOf(a);
          if (idx > -1) u.allergies.splice(idx, 1);
          else u.allergies.push(a);
          FC.App.render(false);
        };
      });

      return { view: view, actions: actions };
    }
  };
})(window);
