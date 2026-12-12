package cn.freshchef.report.api;

import lombok.Getter;
import lombok.Setter;

/** 月报月份列表项（API-RPT-02 months[] 元素）。 */
@Getter
@Setter
public class MonthView {

    private String month;
    private Boolean archived;
}
