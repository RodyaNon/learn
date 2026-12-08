package com.rodya.schedule;

import java.util.concurrent.PriorityBlockingQueue;

public class ScheduleService {

    Trigger trigger = new Trigger();

    void schedule(Runnable r, long delay,String name) {
        Job job = new Job();
        job.setTask(r);
        job.setJobName(name);
        job.setDelay(delay);
        job.setStartTime(System.currentTimeMillis() + delay);
        trigger.queue.add(job);
        // 为何要唤醒一次？？
        // 因为假设第一个任务是等 5 秒 park了，第二个等2秒任务加入时还在park，
        // 自然我们需要在每加一个新任务时去唤醒下，提醒他再去队列最前面拿
        trigger.wakeup();
    }
}
