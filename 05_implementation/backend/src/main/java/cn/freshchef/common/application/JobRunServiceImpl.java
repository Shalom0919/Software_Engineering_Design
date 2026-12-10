package cn.freshchef.common.application;

import cn.freshchef.common.api.JobCommand;
import cn.freshchef.common.api.JobLease;
import cn.freshchef.common.api.JobRunService;
import cn.freshchef.common.api.NotImplementedYetException;
import cn.freshchef.common.domain.JobStatus;
import org.springframework.stereotype.Service;

/** JobRunService 的实现骨架：方法体尚未实现，见详细设计第 4 章与第 6 章。 */
@Service
public class JobRunServiceImpl implements JobRunService {

    @Override
    public JobLease beginJob(JobCommand cmd) {
        throw new NotImplementedYetException("JobRunService.beginJob");
    }

    @Override
    public void finishJob(JobLease lease, JobStatus status, String summary) {
        throw new NotImplementedYetException("JobRunService.finishJob");
    }
}
