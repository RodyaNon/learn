package com.rodya.threadpool;

import java.util.concurrent.RejectedExecutionException;

public class ThrowRejectHandler implements RejectHandler {
    @Override
    public void reject(Runnable runnable,MyThreadPool pool) {
        throw new RuntimeException("阻塞队列满了！");
    }
}
