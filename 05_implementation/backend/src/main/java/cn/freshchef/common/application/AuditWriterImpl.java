package cn.freshchef.common.application;

import cn.freshchef.common.api.AuditCommand;
import cn.freshchef.common.api.AuditWriter;
import cn.freshchef.common.api.NotImplementedYetException;
import org.springframework.stereotype.Service;

/** AuditWriter 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class AuditWriterImpl implements AuditWriter {

    @Override
    public void appendAudit(AuditCommand cmd) {
        throw new NotImplementedYetException("AuditWriter.appendAudit");
    }
}
