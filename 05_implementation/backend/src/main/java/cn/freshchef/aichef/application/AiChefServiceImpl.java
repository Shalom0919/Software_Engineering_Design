package cn.freshchef.aichef.application;

import java.util.List;
import cn.freshchef.aichef.api.AiChefService;
import cn.freshchef.aichef.api.AiFeedbackCommand;
import cn.freshchef.aichef.api.AiGenerateCommand;
import cn.freshchef.aichef.api.AiPlanView;
import cn.freshchef.aichef.api.AiSelectionCommand;
import cn.freshchef.aichef.api.IngredientView;
import cn.freshchef.aichef.api.QuotaView;
import cn.freshchef.common.api.Actor;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.api.Page;
import cn.freshchef.common.api.PageQuery;
import cn.freshchef.inventory.api.DeductionPlan;
import org.springframework.stereotype.Service;

/** AiChefService 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class AiChefServiceImpl implements AiChefService {

    @Override
    public AiPlanView generate(Actor actor, AiGenerateCommand cmd) {
        throw new NotImplementedYetException("AiChefService.generate");
    }

    @Override
    public Page<AiPlanView> history(Actor actor, PageQuery query) {
        throw new NotImplementedYetException("AiChefService.history");
    }

    @Override
    public List<IngredientView> ingredients(Long userId, Long recordId, String dishKey) {
        throw new NotImplementedYetException("AiChefService.ingredients");
    }

    @Override
    public void feedback(Actor actor, AiFeedbackCommand cmd) {
        throw new NotImplementedYetException("AiChefService.feedback");
    }

    @Override
    public void deleteHistory(Actor actor, Long recordId) {
        throw new NotImplementedYetException("AiChefService.deleteHistory");
    }

    @Override
    public QuotaView quota(Actor actor) {
        throw new NotImplementedYetException("AiChefService.quota");
    }

    @Override
    public DeductionPlan preview(Actor actor, AiSelectionCommand cmd) {
        throw new NotImplementedYetException("AiChefService.preview");
    }
}
