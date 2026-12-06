/* ==========================================================================
   mp06_recipe — 全幅食物摄影头图 + 悬浮磨砂按钮 + 菜谱详情 (UC-07, UC-08, U26)
   ========================================================================== */
(function (global) {
  const FC = (global.FC = global.FC || {});
  const I = FC.Icons;
  const A = FC.Artwork;
  const esc = FC.esc;

  FC.Screens.Recipe = {
    render: function (st, Store) {
      const recipe = st.recipes.find(function (r) { return r.id === st.selectedRecipeId; }) || st.recipes[0];
      const servings = st.recipeView.servings || recipe.servings;
      const scale = servings / recipe.servings;
      const fav = Store.isFavorited('RECIPE:' + recipe.id);

      const invMap = {};
      st.inventory.forEach(function (item) {
        if (item.status === 'OVERDUE') return;
        if (!invMap[item.name]) invMap[item.name] = item;
      });

      const fmtQty = function (ing) {
        if (ing.qty === 0) return '适量';
        const q = Math.round(ing.qty * scale * 10) / 10;
        return q + '\u00A0' + ing.unit;
      };

      const ingsHtml = recipe.ingredients.map(function (ing) {
        const inv = invMap[ing.name];
        let badgeHtml;
        if (!inv && ing.qty === 0) {
          badgeHtml = '<span class="badge badge-overdue">按需取用</span>';
        } else if (!inv) {
          badgeHtml = '<span class="badge badge-near"><span class="badge-dot" aria-hidden="true"></span>缺料</span>';
        } else if (inv.status === 'URGENT') {
          badgeHtml = '<span class="badge badge-urgent"><span class="badge-dot" aria-hidden="true"></span>有 · 临期</span>';
        } else {
          badgeHtml = '<span class="badge badge-fresh"><span class="badge-dot" aria-hidden="true"></span>冰箱有</span>';
        }
        return (
          '<div style="display:flex;align-items:center;gap:10px;padding:10px 0;border-bottom:1px solid var(--border-hairline)">' +
            '<span style="flex:1;font-size:var(--text-body);font-weight:500">' + esc(ing.name) + '</span>' +
            '<span class="tabular" style="font-size:var(--text-ui);color:var(--text-secondary)">' + esc(fmtQty(ing)) + '</span>' +
            badgeHtml +
          '</div>'
        );
      }).join('');

      const missingList = recipe.ingredients
        .filter(function (ing) { return ing.qty > 0 && !invMap[ing.name]; })
        .map(function (ing) { return { name: ing.name, qty: Math.round(ing.qty * scale * 10) / 10, unit: ing.unit }; });

      const deductList = recipe.ingredients
        .filter(function (ing) { return ing.qty > 0 && !!invMap[ing.name]; })
        .map(function (ing) {
          const inv = invMap[ing.name];
          return {
            name: ing.name,
            qty: Math.round(ing.qty * scale * 10) / 10,
            unit: ing.unit,
            text: '−' + fmtQty(ing) + ' · 冰箱现有 ' + inv.qty + '\u00A0' + inv.unit + '（' + inv.due + ' 到期）'
          };
        });

      const usesUrgentCount = recipe.ingredients.filter(function (g) { return invMap[g.name] && invMap[g.name].status === 'URGENT'; }).length;

      const view =
        '<div class="recipe-full-hero photo-frame">' +
          A.dishArt(recipe.art, recipe.name) +
          '<div class="recipe-floating-actions">' +
            '<a href="#Tonight" data-go="Tonight" class="glass-circle-btn" aria-label="返回">' + I.icon('chevronLeft', { size: 20, stroke: 2.2 }) + '</a>' +
            '<button type="button" class="glass-circle-btn" aria-label="' + (fav ? '取消收藏菜谱' : '收藏菜谱') + '" aria-pressed="' + (fav ? 'true' : 'false') + '" style="color:' + (fav ? 'var(--heart-active)' : 'currentColor') + '" data-action="toggleFav">' +
              I.dualIcon('heart', 'heartSolid', fav, { size: 20, stroke: 1.9 }) +
            '</button>' +
          '</div>' +
        '</div>' +

        '<main class="recipe-sheet-body" id="main">' +
          '<div>' +
            '<h1 style="font-size:1.5rem;line-height:1.2;font-weight:700;letter-spacing:-0.02em">' + esc(recipe.name) + '</h1>' +
            '<p class="tabular" style="margin-top:6px;font-size:var(--text-caption);color:var(--text-secondary)">' +
              esc(recipe.sourceLabel) + ' · ' + esc(recipe.tags[0] || '家常菜') + ' · ' + recipe.time + '&nbsp;分钟' +
              (usesUrgentCount > 0 ? ' · 可消耗 ' + usesUrgentCount + '&nbsp;样临期' : '') +
            '</p>' +
          '</div>' +

          '<section aria-label="所需食材">' +
            '<div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:6px">' +
              '<h2 style="font-size:var(--text-heading);font-weight:700">用料明细</h2>' +
              '<div class="stepper" aria-label="调整菜谱份量">' +
                '<button type="button" class="stepper-btn" aria-label="减少份量" data-action="less">' + I.icon('minus', { size: 15, stroke: 2 }) + '</button>' +
                '<span class="stepper-val tabular">' + servings + '&nbsp;人份</span>' +
                '<button type="button" class="stepper-btn" aria-label="增加份量" data-action="more">' + I.icon('plus', { size: 15, stroke: 2 }) + '</button>' +
              '</div>' +
            '</div>' +
            '<div>' + ingsHtml + '</div>' +
          '</section>' +

          '<section class="section-stack" style="gap:12px" aria-label="烹饪步骤">' +
            '<h2 style="font-size:var(--text-heading);font-weight:700">做法步骤</h2>' +
            recipe.steps.map(function (s, idx) {
              return (
                '<div class="step-item">' +
                  '<span class="step-num tabular">0' + (idx + 1) + '</span>' +
                  '<p style="flex:1;font-size:var(--text-body);line-height:1.6;color:var(--text-secondary)">' + esc(s) + '</p>' +
                '</div>'
              );
            }).join('') +
          '</section>' +
        '</main>' +

        '<div class="bottom-bar">' +
          '<div class="bottom-bar-row">' +
            '<button type="button" class="btn btn-secondary btn-pill" style="flex:1" data-action="addMissing">缺料加入清单</button>' +
            '<button type="button" class="btn btn-lg btn-primary btn-pill" style="flex:1.25" data-action="openDeduct">做完了，扣减库存</button>' +
          '</div>' +
        '</div>';

      let overlay = '';
      if (st.recipeView.deductSheetOpen) {
        overlay =
          '<div class="overlay-backdrop">' +
            '<button type="button" class="overlay-dismiss" data-close aria-label="关闭扣减预览" data-action="closeDeduct"></button>' +
            '<div class="sheet-panel" role="dialog" aria-modal="true" aria-labelledby="deduct-title">' +
              '<div class="sheet-grabber" aria-hidden="true"></div>' +
              '<h2 id="deduct-title" class="tabular" style="font-size:1.125rem;font-weight:700">扣减预览（' + servings + '&nbsp;人份）</h2>' +
              '<p style="font-size:var(--text-micro);color:var(--text-secondary)">同名食材优先扣除临近过期批次；标注“适量”的调料不扣减。</p>' +
              '<div class="sheet-scroll">' +
                (deductList.length
                  ? deductList.map(function (d) {
                      return '<div style="display:flex;justify-content:space-between;gap:10px;padding:9px 0;border-bottom:1px solid var(--border-hairline);font-size:var(--text-ui)">' +
                        '<span style="font-weight:500">' + esc(d.name) + '</span>' +
                        '<span class="tabular" style="color:var(--text-secondary);text-align:end">' + esc(d.text) + '</span>' +
                      '</div>';
                    }).join('')
                  : '<p style="font-size:var(--text-caption);color:var(--text-secondary)">当前冰箱中没有可扣减的在库主料。</p>') +
              '</div>' +
              '<button type="button" class="btn btn-lg btn-primary btn-pill" style="width:100%" data-action="confirmDeduct" data-autofocus>确认扣减库存</button>' +
            '</div>' +
          '</div>';
      }

      return {
        view: view,
        overlay: overlay,
        actions: {
          toggleFav: function () { Store.toggleFavoriteRecipe(recipe.id); },
          less: function () { Store.stepRecipeServings(-1); },
          more: function () { Store.stepRecipeServings(1); },
          addMissing: function () { Store.addMissingToShopping(missingList, recipe.name); },
          openDeduct: function () { st.recipeView.deductSheetOpen = true; FC.App.render(false); },
          closeDeduct: function () { st.recipeView.deductSheetOpen = false; FC.App.render(false); },
          confirmDeduct: function () { Store.deductInventoryByList(deductList, recipe.name); }
        }
      };
    }
  };
})(window);
