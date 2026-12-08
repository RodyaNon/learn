package com.rodya.threadpool;

import org.apache.dubbo.common.threadpool.ThreadPool;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class MyThreadPool {
    private final int coreSize;
    private final int maxSize;
    private final int timeout;
    private final TimeUnit timeUnit;
    public final BlockingQueue<Runnable> workQueue;
    private final RejectHandler rejectHandler;
    MyThreadPool(int coreSize,int maxSize,int timeout,TimeUnit timeUnit,BlockingQueue<Runnable> workQueue,RejectHandler rejectHandler) {
        this.coreSize = coreSize;
        this.maxSize = maxSize;
        this.timeout = timeout;
        this.timeUnit = timeUnit;
        this.workQueue = workQueue;
        this.rejectHandler = rejectHandler;
    }

    List<Thread> supportThreadPool = new ArrayList<>();
    List<Thread> coreThreadPool = new ArrayList<>();

    void execute(Runnable command) {
        if (coreThreadPool.size() < coreSize) {
            Thread t = new CoreThread(command, "CoreThread-"+coreThreadPool.size());
            coreThreadPool.add(t);
            t.start();
            return;
        }
        if (workQueue.offer(command)) {
            return;
        }

        if (coreThreadPool.size() + supportThreadPool.size() < maxSize) {
            Thread t = new SupportThread(command, "SupportThread-"+supportThreadPool.size());
            supportThreadPool.add(t);
            t.start();
            return;
        }

        if (!workQueue.offer(command)) {
            System.out.println(Thread.currentThread()+"--我把任务丢了");
            rejectHandler.reject(command,this);

        }
    }

    void shutdown(){
        for (Thread thread : coreThreadPool) {
            CoreThread worker = (CoreThread) thread;
            worker.running = false;
            worker.interrupt();
        }
        for (Thread thread : supportThreadPool) {
            SupportThread worker = (SupportThread) thread;
            worker.running = false;
            worker.interrupt();
        }
        System.out.println("撤退了，兄弟们");
    }

    class CoreThread extends Thread {
        private final Runnable firstTask;
        private volatile boolean running = true;

        public CoreThread(Runnable command, String name) {
            this.firstTask = command;
            this.setName(name);
        }

        @Override
        public void run() {
            firstTask.run();
            while (running) {
                try {
                    Runnable r = workQueue.take();
                    r.run();
                } catch (InterruptedException e) {
                    running = false;
                    Thread.currentThread().interrupt();
                }
            }
        }
    }
    
    class SupportThread extends Thread {
        private final Runnable firstTask;
        private volatile boolean running = true;

        public SupportThread(Runnable command, String name) {
            this.firstTask = command;
            this.setName(name);
        }

        @Override
        public void run() {
            firstTask.run();
            while (running) {
                try {
                    Runnable r = workQueue.poll(timeout, timeUnit);
                    if(r == null){
                        break;
                    }
                    r.run();
                } catch (InterruptedException e) {
                    running = false;
                    Thread.currentThread().interrupt();
                }
                supportThreadPool.remove(Thread.currentThread());
            }
        }
    }


}
