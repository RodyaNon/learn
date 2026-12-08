package com.rodya.spring.sub;

import com.rodya.spring.Autowired;
import com.rodya.spring.Component;
import com.rodya.spring.PostConstruct;



@Component(name = "myDog")
public class Dog implements Animal {


    @Log
    public void call(){
        System.out.println("我的刀盾！");
    }

    public void call1(){
        System.out.println("我的刀盾2！");
    }

    @PostConstruct
    public void init() {
    }
}
