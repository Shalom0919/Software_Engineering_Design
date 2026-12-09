package cn.freshchef.common.domain;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/** 计量单位枚举：g、kg、斤、ml、L、个、颗、瓶、盒、袋、包、把。数据库与 JSON 都使用其代码值（如 "斤"）。 */
public enum Unit {
    G("g"),
    KG("kg"),
    JIN("斤"),
    ML("ml"),
    L("L"),
    PIECE("个"),
    GRAIN("颗"),
    BOTTLE("瓶"),
    BOX("盒"),
    BAG("袋"),
    PACK("包"),
    BUNCH("把");

    @EnumValue
    @JsonValue
    private final String code;

    Unit(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    @JsonCreator
    public static Unit fromCode(String code) {
        for (Unit u : values()) {
            if (u.code.equals(code)) {
                return u;
            }
        }
        throw new IllegalArgumentException("未知计量单位：" + code);
    }
}
