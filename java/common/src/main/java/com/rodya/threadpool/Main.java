package com.rodya.threadpool;

import org.springframework.aop.framework.ReflectiveMethodInvocation;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        MyThreadPool pool = new MyThreadPool(3,5,
                1, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(3),
                new DiscardOldestRejectHandler());
        for (int i = 0; i < 9; i++) {
            int finalI = i;
            pool.execute(()->{
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {

                }
                System.out.println(Thread.currentThread().getName() + " " + finalI);
            });
        }
        pool.shutdown();
        System.out.println("主线程结束！");
    }

}
