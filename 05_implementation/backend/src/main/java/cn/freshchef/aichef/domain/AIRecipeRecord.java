package cn.freshchef.aichef.domain;

import java.util.List;
import cn.freshchef.aichef.api.AiDish;
import cn.freshchef.common.domain.AiFeedback;
import cn.freshchef.common.domain.BaseEntity;
import cn.freshchef.inventory.api.FoodSnapshot;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Getter;
import lombok.Setter;

/** 对应表 ai_recipe_record（详细设计第 3 章 AIRecipeRecord）。 */
@Getter
@Setter
@TableName(value = "ai_recipe_record", autoResultMap = true)
public class AIRecipeRecord extends BaseEntity {

    /** 历史归属（与 recordId、userId 共用说明） */
    @TableId(type = IdType.AUTO)
    private Long recordId;

    /** 历史归属（与 recordId、userId 共用说明） */
    private Long userId;

    /** 结构化输入食材和菜品；JSON 类型处理器（与 urgentSnapshot、recipesContent 共用说明） */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<FoodSnapshot> urgentSnapshot;

    /** 结构化输入食材和菜品；JSON 类型处理器（与 urgentSnapshot、recipesContent 共用说明） */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<AiDish> recipesContent;

    /** 生成时人数和反馈（与 householdSize、feedback 共用说明） */
    private Integer householdSize;

    /** 生成时人数和反馈（与 householdSize、feedback 共用说明） */
    private AiFeedback feedback;

    /** 用户内唯一的请求编号，用于保存和响应重试 */
    private String requestId;

    /** 逻辑删除标志（0 正常 / 1 已删除）。 */
    @TableLogic
    private Boolean deleted;
}
