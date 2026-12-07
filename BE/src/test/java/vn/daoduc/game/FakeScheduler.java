package vn.daoduc.game;

import vn.daoduc.game.service.GameScheduler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Đồng hồ giả: chỉ chạy khi test gọi advance(), nhờ vậy test không phải chờ thật. */
class FakeScheduler implements GameScheduler {

    private static final class Job {
        final long at;
        final Runnable task;

        Job(long at, Runnable task) {
            this.at = at;
            this.task = task;
        }
    }

    private final List<Job> jobs = new ArrayList<>();
    private long now = 1_000_000;

    @Override
    public long now() {
        return now;
    }

    @Override
    public Runnable schedule(Runnable task, long delayMillis) {
        Job job = new Job(now + delayMillis, task);
        jobs.add(job);
        return () -> jobs.remove(job);
    }

    void advanceSeconds(double seconds) {
        long target = now + (long) (seconds * 1000);
        while (true) {
            Job next = jobs.stream().filter(j -> j.at <= target)
                    .min(Comparator.comparingLong(j -> j.at)).orElse(null);
            if (next == null) {
                break;
            }
            jobs.remove(next);
            now = next.at;
            next.task.run();
        }
        now = target;
    }

    int pending() {
        return jobs.size();
    }
}
