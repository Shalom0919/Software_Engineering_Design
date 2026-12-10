package cn.freshchef.sysadmin.api;

import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.common.domain.StorageZone;
import cn.freshchef.common.domain.Unit;
import java.math.BigDecimal;

/**
 * 字典项（API-SYS-06 列表元素；也是 match 的返回）。inventory、preentry、shopping 用它取品类、
 * 默认分区、三个分区的默认保质期、基本单位与单人日耗速。
 */
public record DictionaryView(Long dictId, String stdName, ItemType itemType, Category category,
                             StorageZone defaultZone, Integer fridgeDefaultDays, Integer freezerDefaultDays,
                             Integer ambientDefaultDays, Unit baseUnit, BigDecimal dailyRatePerPerson) {
}
