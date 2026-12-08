package com.rodya.threadpool;

public class DiscardOldestRejectHandler implements RejectHandler{

    @Override
    public void reject(Runnable runnable,MyThreadPool pool) {
        pool.workQueue.poll();
        pool.execute(runnable);
    }
}
