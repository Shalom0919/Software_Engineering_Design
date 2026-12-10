package cn.freshchef.common;

import static org.assertj.core.api.Assertions.assertThat;

import cn.freshchef.common.api.JobCommand;
import cn.freshchef.common.api.JobLease;
import cn.freshchef.common.api.JobRunService;
import cn.freshchef.common.domain.JobStatus;
import cn.freshchef.support.WebTestBase;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** job_run_log：成功不重跑、失败或中断可重跑、本进程内互斥。 */
class JobRunServiceTest extends WebTestBase {

    @Autowired
    private JobRunService jobs;

    @Test
    void failedJobCanRerunSucceededJobCannot() {
        JobCommand cmd = new JobCommand("J1", LocalDate.of(2026, 12, 1));
        JobLease first = jobs.beginJob(cmd);
        assertThat(first).isNotNull();
        assertThat(jobs.beginJob(cmd)).as("本进程正在运行").isNull();
        jobs.finishJob(first, JobStatus.FAILED, "x".repeat(600));

        JobLease second = jobs.beginJob(cmd);
        assertThat(second.attempt()).isEqualTo(2);
        jobs.finishJob(second, JobStatus.SUCCESS, "迁移 12 条");
        assertThat(jobs.beginJob(cmd)).as("当天已成功").isNull();
        assertThat(jdbc.queryForObject("SELECT summary FROM job_run_log WHERE id = ?", String.class, second.id()))
                .isEqualTo("迁移 12 条");
    }
}
