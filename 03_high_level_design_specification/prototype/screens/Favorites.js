/* ==========================================================================
   mp14_favorites — 我的收藏与 AI 配菜历史双标签页 (UC-09, UC-11b, U14)
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const A = FC.Artwork;
  const esc = FC.esc;

  FC.Screens.Favorites = {
    render: function (st, Store) {
      const tab = st.favoritesView.tab;
      const isFav = tab === 'FAV';

      const favListHtml = st.favorites.length
        ? st.favorites.map(function (f) {
            const isAi = f.type === 'AI_DISH';
            const off = !!f.offline;
            return (
              '<article class="surface-elevated card-pad" style="display:flex;flex-direction:column;gap:10px;' + (off ? 'opacity:0.72' : '') + '">' +
                '<div style="display:flex;align-items:center;gap:12px">' +
                  '<div class="photo-frame" style="width:58px;height:58px;border-radius:12px;flex:none;' + (off ? 'filter:grayscale(1)' : '') + '">' + A.dishArt(f.art, f.name) + '</div>' +
                  '<div style="flex:1;min-width:0">' +
                    '<div style="display:flex;align-items:center;justify-content:space-between;gap:6px">' +
                      '<h2 style="font-size:var(--text-heading);font-weight:600;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">' + esc(f.name) + '</h2>' +
                      '<span class="badge ' + (off ? 'badge-overdue' : (isAi ? 'badge-ice' : 'badge-fresh')) + '">' + (off ? '已下架' : (isAi ? 'AI 快照' : '公开菜谱')) + '</span>' +
                    '</div>' +
                    '<p style="font-size:var(--text-micro);color:var(--text-secondary);margin-top:3px">' + esc(f.meta) + '</p>' +
                  '</div>' +
                '</div>' +
                '<div style="display:flex;justify-content:flex-end;gap:8px">' +
                  (!off
                    ? '<button type="button" class="btn btn-outline btn-sm btn-pill" data-action="openFav-' + f.key + '">查看做法</button>'
                    : '') +
                  '<button type="button" class="btn btn-secondary btn-sm btn-pill" data-action="unfav-' + f.key + '">取消收藏</button>' +
                '</div>' +
              '</article>'
            );
          }).join('')
        : '<div class="surface-inset card-pad" style="text-align:center;padding:28px 16px;display:flex;flex-direction:column;align-items:center;gap:10px"><p style="font-weight:600">暂无收藏菜谱</p><p style="font-size:var(--text-caption);color:var(--text-secondary)">去发现广场或 AI 配菜收藏喜欢的菜品吧。</p><a href="#Discover" data-go="Discover" class="btn btn-primary btn-sm btn-pill">去逛发现广场</a></div>';

      const hisListHtml = st.aiChef.history.length
        ? st.aiChef.history.map(function (h, idx) {
            return (
              '<article class="surface-elevated card-pad section-stack" style="gap:8px">' +
                '<div style="display:flex;align-items:center;justify-content:space-between;gap:8px">' +
                  '<span class="tabular" style="font-size:var(--text-micro);color:var(--text-secondary)">' + esc(h.date) + ' · ' + st.user.people + ' 人</span>' +
                  '<span class="badge ' + (h.fb === 'USEFUL' ? 'badge-fresh' : 'badge-ice') + '">' + (h.fb === 'USEFUL' ? '已评好用' : '已自动留存') + '</span>' +
                '</div>' +
                '<h2 style="font-size:var(--text-heading);font-weight:600">' + esc(h.dishes.join(' / ')) + '</h2>' +
                '<p style="font-size:var(--text-micro);color:var(--text-secondary)">输入临期食材快照：' + esc(h.input) + '</p>' +
                '<div style="display:flex;justify-content:flex-end;gap:8px">' +
                  '<button type="button" class="btn btn-outline btn-sm btn-pill" data-action="reuseHis-' + idx + '">缺料复用到清单</button>' +
                  '<button type="button" class="btn btn-danger-soft btn-sm btn-pill" data-action="delHis-' + idx + '">删除历史</button>' +
                '</div>' +
              '</article>'
            );
          }).join('')
        : '<div class="surface-inset card-pad" style="text-align:center;padding:28px 16px;display:flex;flex-direction:column;align-items:center;gap:10px"><p style="font-weight:600">暂无 AI 配菜历史</p><a href="#AiChef" data-go="AiChef" class="btn btn-primary btn-sm btn-pill">去试试 AI 配菜</a></div>';

      const view =
        '<header class="sub-header">' +
          '<a href="#Me" data-go="Me" class="icon-btn" aria-label="返回我的">' + I.icon('chevronLeft', { size: 22, stroke: 2 }) + '</a>' +
          '<h1 class="sub-header-title">我的收藏与 AI 历史</h1>' +
        '</header>' +

        '<main class="screen-scroll" id="main">' +
          '<div class="seg-track" role="tablist" aria-label="切换收藏与历史">' +
            '<button type="button" class="seg-btn tabular" role="tab" id="tab-fav" aria-selected="' + (isFav ? 'true' : 'false') + '" data-action="toFav">菜谱收藏（' + st.favorites.length + '）</button>' +
            '<button type="button" class="seg-btn tabular" role="tab" id="tab-his" aria-selected="' + (!isFav ? 'true' : 'false') + '" data-action="toHis">AI 历史（' + st.aiChef.history.length + '）</button>' +
          '</div>' +

          '<p style="font-size:var(--text-micro);color:var(--text-secondary)">' +
            (isFav
              ? 'U14 独立快照：已收藏的 AI 菜品独立保存，删除 AI 配菜历史不会影响此处收藏。'
              : 'AI 成功生成的配菜方案先写库留存再返回，可随时复用缺料或清理历史记录。') +
          '</p>' +

          '<section class="section-stack" style="gap:12px" role="tabpanel" aria-labelledby="' + (isFav ? 'tab-fav' : 'tab-his') + '">' +
            (isFav ? favListHtml : hisListHtml) +
          '</section>' +
        '</main>';

      const actions = {
        toFav: function () { st.favoritesView.tab = 'FAV'; FC.App.render(false); },
        toHis: function () { st.favoritesView.tab = 'HIS'; FC.App.render(false); }
      };

      st.favorites.forEach(function (f) {
        actions['unfav-' + f.key] = function () { Store.removeFavorite(f.key); };
        actions['openFav-' + f.key] = function () {
          if (f.type === 'RECIPE') Store.openRecipe(f.id);
          else FC.App.go('AiChef', true);
        };
      });

      st.aiChef.history.forEach(function (h, idx) {
        actions['reuseHis-' + idx] = function () {
          Store.addMissingToShopping([{ name: '淀粉', qty: 15, unit: '克' }], h.dishes[0] || 'AI 配菜');
        };
        actions['delHis-' + idx] = function () { Store.deleteAiHistory(idx); };
      });

      return { view: view, actions: actions };
    }
  };
})(window);
