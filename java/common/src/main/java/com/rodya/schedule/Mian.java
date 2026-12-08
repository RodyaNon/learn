package com.rodya.schedule;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Mian {

    public static void main(String[] args) throws InterruptedException {
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("HH:mm:ss SSS");
        ScheduleService scheduleService = new ScheduleService();
        scheduleService.schedule(()->{
            System.out.println(LocalDateTime.now().format(dtf) +" 这是 100毫秒一次的");
        },1000,"任务1");

        Thread.sleep(1000);
        System.out.println("添加一个每200毫秒打印一个2的定时任务");
        scheduleService.schedule(()->{
            System.out.println(LocalDateTime.now().format(dtf) +" 这是 200毫秒一次的");
        },2000,"任务2");
    }
}
