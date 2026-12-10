package cn.freshchef.common.api;

import cn.freshchef.common.domain.JobStatus;

/**
 * 定时任务运行记录：job_run_log 每个任务每个业务日一行。
 */
public interface JobRunService {

    /**
     * 记录任务运行状态；单实例本地互斥配合唯一任务/日期，成功任务不重跑。
     *
     * @return 租约；该任务当天已成功，或本进程内正在运行时返回 null，调用方直接跳过
     */
    JobLease beginJob(JobCommand cmd);

    /** 任务结束时记 SUCCESS 或 FAILED、完成时间与脱敏摘要，并释放本地互斥。 */
    void finishJob(JobLease lease, JobStatus status, String summary);
}
