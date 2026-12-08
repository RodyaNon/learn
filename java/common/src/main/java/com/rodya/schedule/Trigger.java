package com.rodya.schedule;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.logging.LoggingSystemFactory;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.locks.LockSupport;
@Slf4j
public class Trigger {

    PriorityBlockingQueue<Job> queue = new PriorityBlockingQueue<>();
    ExecutorService executorService = Executors.newFixedThreadPool(6);
    Thread thread = new Thread(() -> {
        while (true) {
            // 队列为空则阻塞
            // 虚假唤醒，if的话后面会报空指针，所以要确定 队列不为空
            while (queue.isEmpty()) {
                LockSupport.park();
            }
            Job job = queue.peek();
            if (job.getStartTime() < System.currentTimeMillis()) {
                job = queue.poll();
                executorService.execute(job.getTask());
                System.out.println(job.getJobName() + "触发。");
                job.setStartTime(System.currentTimeMillis() + job.getDelay());
                queue.add(job);
            } else {
                LockSupport.parkUntil(job.getStartTime());
            }
        }
    });

    {
        thread.start();
        log.info("触发器启动了！");
    }
    void wakeup() {
        LockSupport.unpark(thread);
    }

}
