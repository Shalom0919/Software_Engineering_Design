package cn.freshchef.common.api;

/**
 * 定时任务运行记录：job_run_log 任务租约、游标与补偿。
 */
public interface JobRunService {

    /** 记录任务运行状态；单实例本地互斥配合唯一任务/日期，成功任务不重跑。 */
    JobLease beginJob(JobCommand cmd);
}
