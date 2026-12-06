/* ==========================================================================
   mp13_security — 账号安全与微信/账密双向绑定 (UC-01, U8, U21)
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const esc = FC.esc;

  FC.Screens.Security = {
    render: function (st, Store) {
      const u = st.user;
      const err = st.securityView.error;

      const view =
        '<header class="sub-header">' +
          '<a href="#Me" data-go="Me" class="icon-btn" aria-label="返回我的">' + I.icon('chevronLeft', { size: 22, stroke: 2 }) + '</a>' +
          '<h1 class="sub-header-title">账号安全</h1>' +
        '</header>' +

        '<main class="screen-scroll" id="main">' +
          '<section class="section-stack" aria-label="登录方式绑定状态">' +
            '<h2 class="section-heading">登录方式绑定</h2>' +
            '<div class="inset-group">' +
              '<div class="inset-row" style="cursor:default">' +
                '<div style="flex:1;min-width:0">' +
                  '<p style="font-weight:600">微信快捷登录</p>' +
                  '<p style="font-size:var(--text-micro);color:var(--text-secondary)">' + (u.wechatBound ? '已绑定当前微信号（open_id 唯一占用）' : '未绑定微信号，点击可绑定') + '</p>' +
                '</div>' +
                '<button type="button" class="btn ' + (u.wechatBound ? 'btn-outline' : 'btn-primary') + ' btn-sm btn-pill" data-action="toggleWx">' + (u.wechatBound ? '解绑' : '立即绑定') + '</button>' +
              '</div>' +
              '<div class="inset-row" style="cursor:default">' +
                '<div style="flex:1;min-width:0">' +
                  '<p style="font-weight:600">账号密码登录</p>' +
                  '<p style="font-size:var(--text-micro);color:var(--text-secondary)">' + (u.hasPassword ? '用户名：' + esc(u.username) + ' · 可用于微信超时降级' : '未设置密码，建议补设以防微信超时') + '</p>' +
                '</div>' +
                '<span class="badge ' + (u.hasPassword ? 'badge-fresh' : 'badge-near') + '">' + (u.hasPassword ? '已设置' : '未设置') + '</span>' +
              '</div>' +
            '</div>' +
          '</section>' +

          '<section class="section-stack" aria-label="补设或修改密码">' +
            '<h2 class="section-heading">' + (u.hasPassword ? '修改登录密码' : '补设用户名与密码') + '</h2>' +
            '<form class="surface-inset card-pad section-stack" style="gap:12px" data-submit="savePwd" novalidate>' +
              (err ? '<p class="field-error" data-live>' + I.icon('alert', { size: 16, stroke: 2 }) + '<span>' + esc(err) + '</span></p>' : '') +
              '<div class="form-field">' +
                '<label class="form-label" for="sec-user">登录用户名（4 至 16 位）</label>' +
                '<input id="sec-user" name="username" class="text-input" type="text" value="' + esc(u.username) + '" placeholder="字母、数字或下划线">' +
              '</div>' +
              '<div class="form-field">' +
                '<label class="form-label" for="sec-pwd">新密码（8 至 20 位，含大小写字母与数字）</label>' +
                '<input id="sec-pwd" name="password" class="text-input" type="password" placeholder="如 FreshChef2026">' +
              '</div>' +
              '<p style="font-size:var(--text-micro);color:var(--text-secondary);line-height:1.55">密码经 BCrypt 加盐不可逆存储；改密成功后将递增会话版本，立即吊销旧设备令牌并写入不可篡改审计日志。</p>' +
              '<button type="submit" class="btn btn-lg btn-primary btn-pill" style="width:100%">保存密码设置</button>' +
            '</form>' +
          '</section>' +

          '<div class="callout callout-near" role="note">' +
            I.icon('shield', { size: 17, stroke: 2 }) +
            '<p class="callout-body">安全约束（U21）：未设置密码时禁止解绑微信；绑定已被占用的微信号返回 409 拒绝且不合并账号。</p>' +
          '</div>' +
        '</main>';

      return {
        view: view,
        actions: {
          toggleWx: function () { Store.toggleWechatBind(); },
          savePwd: function (form) {
            const un = form.querySelector('[name="username"]').value;
            const pw = form.querySelector('[name="password"]').value;
            Store.savePassword(un, pw);
          }
        }
      };
    }
  };
})(window);
