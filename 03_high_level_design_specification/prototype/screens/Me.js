/* ==========================================================================
   mp10_me — Apple Inset-Grouped 个人中心与居家偏好 (UC-01, UC-02, UC-06, U14)
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const A = FC.Artwork;
  const esc = FC.esc;

  FC.Screens.Me = {
    render: function (st, Store) {
      const u = st.user;
      const activeSheet = st.me.activeSheet;

      const view =
        '<main class="screen-scroll has-dock" id="main" style="padding-top:16px">' +
          '<h1 class="sr-only">我的与居家设置</h1>' +

          '<section style="display:flex;align-items:center;gap:14px" aria-label="用户信息">' +
            '<span style="width:58px;height:58px;border-radius:50%;background:var(--cta-bg);color:var(--cta-fg);display:grid;place-items:center;font-size:1.375rem;font-weight:700;flex:none" aria-hidden="true">' + esc(u.nickname.slice(0, 1)) + '</span>' +
            '<div style="flex:1;min-width:0">' +
              '<p style="font-size:1.375rem;font-weight:700;line-height:1.2;letter-spacing:-0.02em">' + esc(u.nickname) + '</p>' +
              '<p style="font-size:var(--text-caption);color:var(--text-secondary);margin-top:3px">' +
                (u.wechatBound ? '微信已绑定' : '微信未绑定') + ' · ' + (u.hasPassword ? '已设密码' : '未设密码') +
              '</p>' +
            '</div>' +
          '</section>' +

          '<section class="me-bento" aria-label="数据概览">' +
            '<div class="me-bento-tile"><strong class="tabular" style="font-size:1.125rem;font-weight:700">' + st.inventory.length + '</strong><span style="font-size:var(--text-micro);color:var(--text-secondary)">在库食材</span></div>' +
            '<div class="me-bento-tile"><strong class="tabular" style="font-size:1.125rem;font-weight:700">' + st.favorites.length + '</strong><span style="font-size:var(--text-micro);color:var(--text-secondary)">我的收藏</span></div>' +
            '<div class="me-bento-tile"><strong class="tabular" style="font-size:1.125rem;font-weight:700">' + u.aiQuota + '/' + u.aiLimit + '</strong><span style="font-size:var(--text-micro);color:var(--text-secondary)">AI 额度</span></div>' +
          '</section>' +

          '<section class="section-stack" aria-label="居家与提醒设置">' +
            '<h2 class="section-heading">居家与提醒</h2>' +
            '<div class="inset-group">' +
              '<div class="inset-row" style="cursor:default">' +
                '<div style="flex:1;min-width:0">' +
                  '<p style="font-weight:500">居家用餐人数</p>' +
                  '<p style="font-size:var(--text-micro);color:var(--text-secondary)">影响耗速与配菜份量</p>' +
                '</div>' +
                '<div class="stepper" style="background:var(--bg-canvas)">' +
                  '<button type="button" class="stepper-btn" aria-label="减少居家人数" data-action="less">' + I.icon('minus', { size: 15, stroke: 2 }) + '</button>' +
                  '<span class="stepper-val tabular">' + u.people + '&nbsp;人</span>' +
                  '<button type="button" class="stepper-btn" aria-label="增加居家人数" data-action="more">' + I.icon('plus', { size: 15, stroke: 2 }) + '</button>' +
                '</div>' +
              '</div>' +
              '<button type="button" class="inset-row" data-action="sheetAllergy">' +
                '<span style="flex:1">忌口与过敏</span>' +
                '<span style="font-size:var(--text-caption);color:var(--text-secondary)">' + esc(u.allergies.join('、') || '无') + '</span>' +
                '<span style="color:var(--text-tertiary)">' + I.icon('chevronRight', { size: 16, stroke: 2 }) + '</span>' +
              '</button>' +
              '<button type="button" class="inset-row" data-action="sheetTime">' +
                '<span style="flex:1">每日临期提醒</span>' +
                '<span class="tabular" style="font-size:var(--text-caption);color:var(--text-secondary)">' + esc(u.remindTime) + '</span>' +
                '<span style="color:var(--text-tertiary)">' + I.icon('chevronRight', { size: 16, stroke: 2 }) + '</span>' +
              '</button>' +
              '<div class="inset-row" style="cursor:default">' +
                '<div style="flex:1;min-width:0">' +
                  '<p style="font-weight:500">微信订阅消息</p>' +
                  '<p class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">每次授权可收 1&nbsp;条提醒，余 ' + u.pushQuota + '&nbsp;次</p>' +
                '</div>' +
                '<button type="button" class="btn btn-primary btn-sm btn-pill" data-action="grant">授权一次</button>' +
              '</div>' +
            '</div>' +
          '</section>' +

          '<section class="section-stack" aria-label="记录与账号管理">' +
            '<h2 class="section-heading">记录与管理</h2>' +
            '<nav class="inset-group" aria-label="功能导航">' +
              '<a href="#Report" data-go="Report" class="inset-row">' +
                '<span style="flex:1">月度消费与损耗报告</span>' +
                '<span class="tabular" style="font-size:var(--text-caption);color:var(--danger-text);font-weight:600">11&nbsp;月浪费率 12.0%</span>' +
                '<span style="color:var(--text-tertiary)">' + I.icon('chevronRight', { size: 16, stroke: 2 }) + '</span>' +
              '</a>' +
              '<button type="button" class="inset-row" data-action="sheetAi">' +
                '<span style="flex:1">AI 配菜历史</span>' +
                '<span class="tabular" style="font-size:var(--text-caption);color:var(--text-secondary)">' + st.aiChef.history.length + '&nbsp;条</span>' +
                '<span style="color:var(--text-tertiary)">' + I.icon('chevronRight', { size: 16, stroke: 2 }) + '</span>' +
              '</button>' +
              '<button type="button" class="inset-row" data-action="sheetFavs">' +
                '<span style="flex:1">我的收藏</span>' +
                '<span class="tabular" style="font-size:var(--text-caption);color:var(--text-secondary)">' + st.favorites.length + '&nbsp;道</span>' +
                '<span style="color:var(--text-tertiary)">' + I.icon('chevronRight', { size: 16, stroke: 2 }) + '</span>' +
              '</button>' +
              '<button type="button" class="inset-row" data-action="sheetPosts">' +
                '<span style="flex:1">我发布的菜谱</span>' +
                '<span class="tabular" style="font-size:var(--text-caption);color:var(--text-secondary)">' + st.myPosts.length + '&nbsp;篇</span>' +
                '<span style="color:var(--text-tertiary)">' + I.icon('chevronRight', { size: 16, stroke: 2 }) + '</span>' +
              '</button>' +
              '<button type="button" class="inset-row" data-action="sheetSecurity">' +
                '<span style="flex:1">账号安全</span>' +
                '<span style="color:var(--text-tertiary)">' + I.icon('chevronRight', { size: 16, stroke: 2 }) + '</span>' +
              '</button>' +
            '</nav>' +
          '</section>' +

          '<a href="#Login" data-go="Login" class="btn btn-secondary btn-pill" style="width:100%;color:var(--danger-text)">退出登录</a>' +
        '</main>';

      let overlay = '';
      if (activeSheet === 'favs') {
        overlay =
          '<div class="overlay-backdrop">' +
            '<button type="button" class="overlay-dismiss" data-close aria-label="关闭我的收藏" data-action="closeSheet"></button>' +
            '<div class="sheet-panel" role="dialog" aria-modal="true" aria-labelledby="me-fav-title">' +
              '<div class="sheet-grabber" aria-hidden="true"></div>' +
              '<div style="display:flex;align-items:center;justify-content:space-between"><h2 id="me-fav-title" style="font-size:1.125rem;font-weight:700">我的收藏</h2><button type="button" class="icon-btn" aria-label="关闭" data-close data-action="closeSheet">' + I.icon('x', { size: 18, stroke: 2 }) + '</button></div>' +
              '<div class="sheet-scroll">' +
                st.favorites.map(function (f) {
                  return '<div class="surface-inset" style="padding:10px 12px;border-radius:14px;display:flex;align-items:center;gap:10px">' +
                    '<div class="photo-frame" style="width:52px;height:52px;border-radius:10px;flex:none">' + A.dishArt(f.art, f.name) + '</div>' +
                    '<div style="flex:1;min-width:0"><p style="font-size:var(--text-ui);font-weight:600">' + esc(f.name) + '</p><p style="font-size:var(--text-micro);color:var(--text-secondary)">' + esc(f.meta) + '</p></div>' +
                    '<span class="badge ' + (f.type === 'AI_DISH' ? 'badge-ice' : 'badge-fresh') + '">' + (f.type === 'AI_DISH' ? 'AI 快照' : '公开菜谱') + '</span>' +
                  '</div>';
                }).join('') +
              '</div>' +
            '</div>' +
          '</div>';
      } else if (activeSheet === 'posts') {
        overlay =
          '<div class="overlay-backdrop">' +
            '<button type="button" class="overlay-dismiss" data-close aria-label="关闭我发布的菜谱" data-action="closeSheet"></button>' +
            '<div class="sheet-panel" role="dialog" aria-modal="true" aria-labelledby="me-post-title">' +
              '<div class="sheet-grabber" aria-hidden="true"></div>' +
              '<div style="display:flex;align-items:center;justify-content:space-between"><h2 id="me-post-title" style="font-size:1.125rem;font-weight:700">我发布的菜谱</h2><button type="button" class="icon-btn" aria-label="关闭" data-close data-action="closeSheet">' + I.icon('x', { size: 18, stroke: 2 }) + '</button></div>' +
              '<div class="sheet-scroll">' +
                st.myPosts.map(function (p) {
                  return '<div class="surface-inset" style="padding:10px 12px;border-radius:14px;display:flex;align-items:center;justify-content:space-between;gap:10px">' +
                    '<div><p style="font-size:var(--text-ui);font-weight:600">' + esc(p.name) + '</p><p class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">投稿于 ' + esc(p.submittedAt) + ' · ' + esc(p.time) + '</p></div>' +
                    '<span class="badge badge-near">' + esc(p.statusLabel) + '</span>' +
                  '</div>';
                }).join('') +
              '</div>' +
            '</div>' +
          '</div>';
      } else if (activeSheet === 'security') {
        overlay =
          '<div class="overlay-backdrop">' +
            '<button type="button" class="overlay-dismiss" data-close aria-label="关闭账号安全" data-action="closeSheet"></button>' +
            '<div class="sheet-panel" role="dialog" aria-modal="true" aria-labelledby="me-sec-title">' +
              '<div class="sheet-grabber" aria-hidden="true"></div>' +
              '<div style="display:flex;align-items:center;justify-content:space-between"><h2 id="me-sec-title" style="font-size:1.125rem;font-weight:700">账号安全</h2><button type="button" class="icon-btn" aria-label="关闭" data-close data-action="closeSheet">' + I.icon('x', { size: 18, stroke: 2 }) + '</button></div>' +
              '<div class="surface-inset" style="padding:12px 14px;border-radius:14px;display:flex;justify-content:space-between;align-items:center">' +
                '<div><p style="font-size:var(--text-ui);font-weight:600">微信绑定状态</p><p style="font-size:var(--text-micro);color:var(--text-secondary)">已绑定当前微信号</p></div>' +
                '<span class="badge badge-fresh">已绑定</span>' +
              '</div>' +
              '<div class="surface-inset" style="padding:12px 14px;border-radius:14px;display:flex;justify-content:space-between;align-items:center">' +
                '<div><p style="font-size:var(--text-ui);font-weight:600">登录密码</p><p style="font-size:var(--text-micro);color:var(--text-secondary)">用于微信超时降级登录</p></div>' +
                '<button type="button" class="btn btn-outline btn-sm btn-pill" data-action="mockPw">修改密码</button>' +
              '</div>' +
            '</div>' +
          '</div>';
      } else if (activeSheet === 'allergy') {
        overlay =
          '<div class="overlay-backdrop">' +
            '<button type="button" class="overlay-dismiss" data-close aria-label="关闭忌口设置" data-action="closeSheet"></button>' +
            '<form class="sheet-panel" role="dialog" aria-modal="true" aria-labelledby="me-alg-title" data-submit="saveAllergy">' +
              '<div class="sheet-grabber" aria-hidden="true"></div>' +
              '<h2 id="me-alg-title" style="font-size:1.125rem;font-weight:700">设置忌口与过敏食材</h2>' +
              '<div class="form-field">' +
                '<label class="form-label" for="alg-input">用顿号或逗号分隔</label>' +
                '<input id="alg-input" name="allergies" class="text-input" type="text" value="' + esc(u.allergies.join('、')) + '" placeholder="如：香菜、花生" data-autofocus>' +
              '</div>' +
              '<button type="submit" class="btn btn-lg btn-primary btn-pill" style="width:100%">保存忌口设置</button>' +
            '</form>' +
          '</div>';
      } else if (activeSheet === 'time') {
        overlay =
          '<div class="overlay-backdrop">' +
            '<button type="button" class="overlay-dismiss" data-close aria-label="关闭提醒时间设置" data-action="closeSheet"></button>' +
            '<div class="sheet-panel" role="dialog" aria-modal="true" aria-labelledby="me-time-title">' +
              '<div class="sheet-grabber" aria-hidden="true"></div>' +
              '<h2 id="me-time-title" style="font-size:1.125rem;font-weight:700">每日临期提醒时间</h2>' +
              '<p style="font-size:var(--text-caption);color:var(--text-secondary)">每天此时检查红色临期食材并合并发送一次提醒。</p>' +
              '<div style="display:flex;gap:8px">' +
                ['08:00', '09:00', '12:00', '18:00'].map(function (t) {
                  return '<button type="button" class="pill tabular" style="flex:1;justify-content:center" aria-pressed="' + (u.remindTime === t ? 'true' : 'false') + '" data-action="time-' + t + '">' + t + '</button>';
                }).join('') +
              '</div>' +
            '</div>' +
          '</div>';
      }

      const actions = {
        less: function () { Store.setPeople(u.people - 1); },
        more: function () { Store.setPeople(u.people + 1); },
        grant: function () { Store.grantPushQuota(); },
        sheetAi: function () { st.aiChef.historyOpen = true; FC.App.go('AiChef', true); },
        sheetFavs: function () { st.me.activeSheet = 'favs'; FC.App.render(false); },
        sheetPosts: function () { st.me.activeSheet = 'posts'; FC.App.render(false); },
        sheetSecurity: function () { st.me.activeSheet = 'security'; FC.App.render(false); },
        sheetAllergy: function () { st.me.activeSheet = 'allergy'; FC.App.render(false); },
        sheetTime: function () { st.me.activeSheet = 'time'; FC.App.render(false); },
        closeSheet: function () { st.me.activeSheet = null; FC.App.render(false); },
        mockPw: function () { st.me.activeSheet = null; Store.toast('密码安全策略已启用（BCrypt 不可逆加密）'); },
        saveAllergy: function (form) {
          const raw = form.querySelector('[name="allergies"]').value || '';
          u.allergies = raw.split(/[、,，\s]+/).map(function (x) { return x.trim(); }).filter(Boolean);
          st.me.activeSheet = null;
          Store.toast('已更新忌口设置');
        }
      };

      ['08:00', '09:00', '12:00', '18:00'].forEach(function (t) {
        actions['time-' + t] = function () { u.remindTime = t; st.me.activeSheet = null; Store.toast('每日提醒时间已调整为 ' + t); };
      });

      return { view: view, overlay: overlay, actions: actions };
    }
  };
})(window);
