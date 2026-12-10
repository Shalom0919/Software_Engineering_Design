package cn.freshchef.common.application;

import cn.freshchef.common.api.JobCommand;
import cn.freshchef.common.api.JobLease;
import cn.freshchef.common.api.JobRunService;
import cn.freshchef.common.domain.JobRunLog;
import cn.freshchef.common.domain.JobStatus;
import cn.freshchef.common.infrastructure.JobRunLogMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * job_run_log：每个任务每个业务日一行。已成功的不再返回租约；RUNNING（上次中断）与 FAILED 的再次开始时
 * attempt 加 1。同一进程内同一任务同一天只允许一个在跑（单实例本地互斥）。
 */
@Service
public class JobRunServiceImpl implements JobRunService {

    private static final int SUMMARY_MAX = 500;

    private final JobRunLogMapper mapper;
    private final Clock clock;
    private final Set<String> running = ConcurrentHashMap.newKeySet();

    public JobRunServiceImpl(JobRunLogMapper mapper, Clock clock) {
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public JobLease beginJob(JobCommand cmd) {
        String key = cmd.jobKey() + "@" + cmd.businessDate();
        if (!running.add(key)) {
            return null;
        }
        try {
            JobRunLog row = mapper.selectOne(new LambdaQueryWrapper<JobRunLog>()
                    .eq(JobRunLog::getJobKey, cmd.jobKey())
                    .eq(JobRunLog::getBusinessDate, cmd.businessDate()));
            LocalDateTime now = LocalDateTime.now(clock);
            if (row == null) {
                row = new JobRunLog();
                row.setJobKey(cmd.jobKey());
                row.setBusinessDate(cmd.businessDate());
                row.setStatus(JobStatus.RUNNING);
                row.setAttempt(1);
                row.setStartedAt(now);
                mapper.insert(row);
            } else if (row.getStatus() == JobStatus.SUCCESS) {
                running.remove(key);
                return null;
            } else {
                row.setAttempt(row.getAttempt() + 1);
                mapper.update(null, new LambdaUpdateWrapper<JobRunLog>()
                        .eq(JobRunLog::getId, row.getId())
                        .set(JobRunLog::getStatus, JobStatus.RUNNING)
                        .set(JobRunLog::getAttempt, row.getAttempt())
                        .set(JobRunLog::getStartedAt, now)
                        .set(JobRunLog::getCompletedAt, null));
            }
            return new JobLease(row.getId(), cmd.jobKey(), cmd.businessDate(), row.getAttempt());
        } catch (RuntimeException e) {
            running.remove(key);
            throw e;
        }
    }

    @Override
    public void finishJob(JobLease lease, JobStatus status, String summary) {
        try {
            String text = summary != null && summary.length() > SUMMARY_MAX ? summary.substring(0, SUMMARY_MAX) : summary;
            mapper.update(null, new LambdaUpdateWrapper<JobRunLog>()
                    .eq(JobRunLog::getId, lease.id())
                    .set(JobRunLog::getStatus, status)
                    .set(JobRunLog::getCompletedAt, LocalDateTime.now(clock))
                    .set(JobRunLog::getSummary, text));
        } finally {
            running.remove(lease.jobKey() + "@" + lease.businessDate());
        }
    }
}
