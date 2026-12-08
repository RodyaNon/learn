package com.rodya.spring.sub;

import com.rodya.spring.Component;
import com.rodya.spring.PostConstruct;

@Component
public class Cat implements Animal{


    @PostConstruct
    public void init() {
    }

    @Override
    public void call() {
        System.out.println("哈基米南北路多！");
    }
}
