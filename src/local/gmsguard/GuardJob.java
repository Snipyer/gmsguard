package local.gmsguard;

import android.app.job.JobParameters;
import android.app.job.JobService;

public class GuardJob extends JobService {
    @Override public boolean onStartJob(JobParameters p) {
        Guard.apply(this);
        if (p.getJobId() == Guard.JOB_TRIGGER) Guard.schedule(this); // content-trigger jobs are one-shot: re-arm
        return false;
    }
    @Override public boolean onStopJob(JobParameters p) { return true; }
}
