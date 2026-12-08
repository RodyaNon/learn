package com.rodya.schedule;

import lombok.Data;

@Data
public class Job implements Comparable<Job> {

    private Runnable task;
    private String jobName;
    private long startTime;
    private long delay;


    @Override
    public int compareTo(Job o) {
        return Long.compare(this.startTime, o.startTime);
    }
}
