package cn.freshchef.notify.api;

import cn.freshchef.common.api.PageQuery;
import lombok.Getter;
import lombok.Setter;

/** 站内通知列表查询条件（API-NTF-01）。 */
@Getter
@Setter
public class NotificationQuery extends PageQuery {

    private boolean unreadOnly;
}
