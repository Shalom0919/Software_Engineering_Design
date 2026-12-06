/* ==========================================================================
   mp01_login — 沉浸式头图登录与游客入口 (UC-01)
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const A = FC.Artwork;
  const esc = FC.esc;

  FC.Screens.Login = {
    render: function (st, Store) {
      const lg = st.login;
      const isWx = lg.mode === 'wx';
      const locked = lg.fails >= 5;

      const errHtml = lg.fails > 0
        ? '<p id="pw-err" class="field-error" data-live>' +
            I.icon('alert', { size: 16, stroke: 2 }) +
            '<span>' +
            (locked
              ? '连续输错 5&nbsp;次，账号已锁定 15&nbsp;分钟。请稍后再试，或改用微信登录。'
              : '账号或密码有误，还可尝试 ' + (5 - lg.fails) + '&nbsp;次（满 5&nbsp;次锁定 15&nbsp;分钟）。') +
            '</span>' +
          '</p>'
        : '';

      const wxTimeoutHtml = lg.wxTimeout
        ? '<div class="callout callout-near" data-live>' +
            I.icon('clock', { size: 17, stroke: 2 }) +
            '<div class="callout-body">' +
              '<p class="callout-title">微信认证响应超时</p>' +
              '<p>已设过密码的账号可切换“账号密码”登录；尚未设置请稍后重试。</p>' +
            '</div>' +
          '</div>'
        : '';

      const wxPanel =
        '<div class="section-stack" style="gap:12px">' +
          wxTimeoutHtml +
          '<a class="btn btn-lg btn-wechat btn-pill" href="#Main" data-go="Main">' +
            I.icon('wechat', { size: 20 }) +
            '<span>微信一键登录</span>' +
          '</a>' +
          '<p style="font-size:var(--text-micro);color:var(--text-secondary);line-height:1.5;text-align:center">' +
            '首次登录自动建号；登录后可在“账号安全”中补设密码' +
          '</p>' +
        '</div>';

      const pwPanel =
        '<form class="section-stack" style="gap:10px" data-submit="submitPw" novalidate>' +
          '<div class="form-field">' +
            '<label class="sr-only" for="login-user">手机号或用户名</label>' +
            '<input id="login-user" class="text-input" type="text" name="username" autocomplete="username" spellcheck="false" placeholder="手机号或用户名（如 13800138000）" value="' + esc(lg.username) + '">' +
          '</div>' +
          '<div class="form-field">' +
            '<label class="sr-only" for="login-pw">登录密码</label>' +
            '<input id="login-pw" class="text-input" type="password" name="password" autocomplete="current-password" placeholder="密码（8–20 位字母与数字）" aria-invalid="' + (lg.fails > 0 ? 'true' : 'false') + '"' + (lg.fails > 0 ? ' aria-describedby="pw-err"' : '') + '>' +
          '</div>' +
          errHtml +
          '<button type="submit" class="btn btn-lg btn-primary btn-pill" style="width:100%"' + (locked ? ' disabled' : '') + '>登录</button>' +
        '</form>';

      const view =
        '<main class="login-shell" id="main">' +
          '<div class="login-photo-band photo-frame">' +
            A.loginHeroPhoto() +
            '<div class="login-photo-fade" aria-hidden="true"></div>' +
          '</div>' +
          '<div class="login-content">' +
            '<div style="display:flex;align-items:center;gap:12px">' +
              A.brandLogo(44) +
              '<div>' +
                '<h1 style="font-size:1.625rem;line-height:1.15;font-weight:700;letter-spacing:-0.025em">鲜厨管家</h1>' +
                '<p style="font-size:var(--text-caption);color:var(--text-secondary);margin-top:2px">冰箱管理 · 临期提醒 · 买菜规划</p>' +
              '</div>' +
            '</div>' +

            '<div class="seg-track" role="tablist" aria-label="登录方式">' +
              '<button type="button" class="seg-btn" role="tab" id="tab-wx" aria-controls="login-panel" aria-selected="' + (isWx ? 'true' : 'false') + '" data-action="toWx">微信登录</button>' +
              '<button type="button" class="seg-btn" role="tab" id="tab-pw" aria-controls="login-panel" aria-selected="' + (!isWx ? 'true' : 'false') + '" data-action="toPw">账号密码</button>' +
            '</div>' +

            '<div role="tabpanel" id="login-panel" aria-labelledby="' + (isWx ? 'tab-wx' : 'tab-pw') + '">' +
              (isWx ? wxPanel : pwPanel) +
            '</div>' +

            '<div style="margin-top:auto;padding-top:6px;display:flex;flex-direction:column;align-items:center;gap:6px;text-align:center">' +
              '<a href="#Discover" data-go="Discover" class="btn btn-ghost btn-with-trailing" style="min-height:40px">' +
                '<span>先以游客逛逛菜谱</span>' +
                I.icon('chevronRight', { size: 16, stroke: 2 }) +
              '</a>' +
              '<p style="font-size:0.6875rem;color:var(--text-tertiary);line-height:1.45">' +
                '游客可看公开菜谱与保鲜常识；管理员请使用电脑端管理工作台' +
              '</p>' +
            '</div>' +
          '</div>' +
        '</main>';

      return {
        view: view,
        demos: [
          { action: 'demoWxTimeout', label: lg.wxTimeout ? '恢复正常微信认证' : '模拟微信认证超时（降级提示）' },
          { action: 'demoFailPw', label: '模拟输错一次密码（当前 ' + lg.fails + '/5 次）' }
        ],
        actions: {
          toWx: function () { st.login.mode = 'wx'; FC.App.render(false); },
          toPw: function () { st.login.mode = 'pw'; FC.App.render(false); },
          demoWxTimeout: function () {
            st.login.mode = 'wx';
            st.login.wxTimeout = !st.login.wxTimeout;
            FC.App.render(false);
          },
          demoFailPw: function () {
            st.login.mode = 'pw';
            st.login.fails = Math.min(5, st.login.fails + 1);
            FC.App.render(false);
          },
          submitPw: function (form) {
            const u = (form.querySelector('[name="username"]').value || '').trim();
            const p = form.querySelector('[name="password"]').value || '';
            st.login.username = u;
            if (!u || !p) {
              st.login.fails = Math.min(5, st.login.fails + 1);
              FC.App.render(false);
              const pwInput = document.getElementById('login-pw');
              if (pwInput) pwInput.focus();
              return;
            }
            st.login.fails = 0;
            FC.App.go('Main', true);
            Store.toast('欢迎回来，' + st.user.nickname);
          }
        }
      };
    }
  };
})(window);
