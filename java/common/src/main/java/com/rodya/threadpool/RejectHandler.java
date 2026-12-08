package com.rodya.threadpool;

public interface RejectHandler {

    void reject(Runnable runnable,MyThreadPool pool);

}
