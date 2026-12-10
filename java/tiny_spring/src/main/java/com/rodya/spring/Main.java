package com.rodya.spring;

import com.rodya.spring.sub.Dog;

public class Main {
    public static void main(String[] args) throws Exception {
        ApplicationContext ioc = new ApplicationContext("com.rodya.spring",true);
        Dog dog =(Dog) ioc.getBean("myDog");
        dog.call();
    }
}
