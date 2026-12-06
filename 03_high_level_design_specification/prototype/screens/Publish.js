/* ==========================================================================
   mp15_publish — 发布原创菜谱与我的发布审核跟踪 (UC-11b, U16, U26)
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const esc = FC.esc;

  FC.Screens.Publish = {
    render: function (st, Store) {
      const pv = st.publishView;
      const isNew = pv.tab === 'NEW';
      const tags = ['快手菜', '家常菜', '下饭菜', '素菜', '汤羹'];

      const tagOptions = tags.map(function (t) {
        return '<option value="' + t + '"' + (pv.tag === t ? ' selected' : '') + '>' + t + '</option>';
      }).join('');

      const newFormHtml =
        '<form class="section-stack" style="gap:12px" data-submit="submitRecipe" novalidate>' +
          (pv.error ? '<p class="field-error" data-live>' + I.icon('alert', { size: 16, stroke: 2 }) + '<span>' + esc(pv.error) + '</span></p>' : '') +
          '<section class="surface-inset" style="overflow:hidden" aria-label="菜谱基本信息">' +
            '<label class="form-row">' +
              '<span class="form-row-label">菜谱标题</span>' +
              '<input class="form-row-input" type="text" name="title" maxlength="30" placeholder="2 至 30 字，如：家常蚂蚁上树" value="' + esc(pv.title) + '">' +
            '</label>' +
            '<label class="form-row">' +
              '<span class="form-row-label">分类标签</span>' +
              '<span class="select-wrap"><select class="form-select" name="tag">' + tagOptions + '</select><span class="select-chevron">' + I.icon('chevronDown', { size: 15, stroke: 2 }) + '</span></span>' +
            '</label>' +
            '<label class="form-row">' +
              '<span class="form-row-label">基准份数</span>' +
              '<input class="form-row-input tabular" type="number" name="servings" min="1" max="10" value="' + esc(pv.servings) + '">' +
              '<span style="font-size:var(--text-caption);color:var(--text-secondary)">人份</span>' +
            '</label>' +
          '</section>' +

          '<section class="surface-inset card-pad section-stack" style="gap:10px" aria-label="原料与做法">' +
            '<div class="form-field">' +
              '<label class="form-label" for="pub-ing">原料与用量（调料可写“适量”，U26）</label>' +
              '<textarea id="pub-ing" name="ingredients" class="text-area">' + esc(pv.ingredients) + '</textarea>' +
            '</div>' +
            '<div class="form-field">' +
              '<label class="form-label" for="pub-steps">分步做法说明</label>' +
              '<textarea id="pub-steps" name="steps" class="text-area">' + esc(pv.steps) + '</textarea>' +
            '</div>' +
            '<div style="display:flex;align-items:center;justify-content:space-between;gap:8px;padding-top:4px">' +
              '<div>' +
                '<p style="font-size:var(--text-caption);font-weight:600">成品图上传（最多 3 张）</p>' +
                '<p style="font-size:var(--text-micro);color:var(--text-secondary)">经 /api/v1/common/files 校验 JPG/PNG ≤ 5 MB</p>' +
              '</div>' +
              '<button type="button" class="btn btn-outline btn-sm btn-pill" data-action="mockUpload">' + I.icon('camera', { size: 14, stroke: 2 }) + '<span>选图 (1/3)</span></button>' +
            '</div>' +
          '</section>' +

          '<button type="submit" class="btn btn-lg btn-primary btn-pill" style="width:100%">提交内容管理员审核</button>' +
        '</form>';

      const mineListHtml = st.myPosts.map(function (p) {
        const badgeCls = p.status === 'PUBLISHED' ? 'badge-fresh' : (p.status === 'REJECTED' ? 'badge-urgent' : 'badge-near');
        return (
          '<article class="surface-elevated card-pad section-stack" style="gap:8px">' +
            '<div style="display:flex;align-items:center;justify-content:space-between;gap:8px">' +
              '<h2 style="font-size:var(--text-heading);font-weight:600">' + esc(p.name) + '</h2>' +
              '<span class="badge ' + badgeCls + '">' + esc(p.statusLabel) + '</span>' +
            '</div>' +
            '<p class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">' + esc(p.tag || '家常菜') + ' · ' + (p.servings || 2) + ' 人份 · 投稿于 ' + esc(p.submittedAt) + '</p>' +
            (p.rejectReason
              ? '<div class="callout callout-urgent" style="padding:8px 10px">' +
                  I.icon('alert', { size: 15, stroke: 2 }) +
                  '<p class="callout-body" style="font-size:var(--text-micro)">驳回意见：' + esc(p.rejectReason) + '</p>' +
                '</div>' +
                '<button type="button" class="btn btn-outline btn-sm btn-pill" style="align-self:flex-end" data-action="editPost-' + p.id + '">按意见修改重提</button>'
              : '') +
          '</article>'
        );
      }).join('');

      const view =
        '<header class="sub-header">' +
          '<a href="#Discover" data-go="Discover" class="icon-btn" aria-label="返回发现">' + I.icon('chevronLeft', { size: 22, stroke: 2 }) + '</a>' +
          '<h1 class="sub-header-title">发布原创菜谱</h1>' +
        '</header>' +

        '<main class="screen-scroll" id="main">' +
          '<div class="seg-track" role="tablist" aria-label="切换投稿与记录">' +
            '<button type="button" class="seg-btn" role="tab" id="tab-pub-new" aria-selected="' + (isNew ? 'true' : 'false') + '" data-action="toNew">写新菜谱</button>' +
            '<button type="button" class="seg-btn tabular" role="tab" id="tab-pub-mine" aria-selected="' + (!isNew ? 'true' : 'false') + '" data-action="toMine">我的发布（' + st.myPosts.length + '）</button>' +
          '</div>' +

          '<section role="tabpanel" aria-labelledby="' + (isNew ? 'tab-pub-new' : 'tab-pub-mine') + '" class="section-stack" style="gap:12px">' +
            (isNew ? newFormHtml : mineListHtml) +
          '</section>' +
        '</main>';

      const actions = {
        toNew: function () { pv.tab = 'NEW'; FC.App.render(false); },
        toMine: function () { pv.tab = 'MINE'; FC.App.render(false); },
        mockUpload: function () { Store.toast('已校验 JPG 文件魔数并上传 COS，返回对象键'); },
        submitRecipe: function (form) {
          pv.title = form.querySelector('[name="title"]').value;
          pv.tag = form.querySelector('[name="tag"]').value;
          pv.servings = form.querySelector('[name="servings"]').value;
          pv.ingredients = form.querySelector('[name="ingredients"]').value;
          pv.steps = form.querySelector('[name="steps"]').value;
          Store.submitFullRecipe(pv);
        }
      };

      st.myPosts.forEach(function (p) {
        actions['editPost-' + p.id] = function () {
          pv.title = p.name;
          pv.tag = p.tag || '家常菜';
          pv.servings = String(p.servings || 2);
          pv.tab = 'NEW';
          Store.toast('已载入草稿，修改后可重新提交审核');
        };
      });

      return { view: view, actions: actions };
    }
  };
})(window);
