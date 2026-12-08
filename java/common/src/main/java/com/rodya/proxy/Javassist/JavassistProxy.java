package com.rodya.proxy.Javassist;

import javassist.*;

// vm option --add-opens java.base/java.lang=ALL-UNNAMED
public class JavassistProxy {
    public static void main(String[] args) throws Exception {
        ClassPool pool = ClassPool.getDefault();

        // ---------- 1. 从零造一个类：字段 + 构造器 + 三个方法 ----------
        CtClass cc = pool.makeClass("demo.runtime.Person");
        cc.addField(CtField.make("private String name;", cc));
        cc.addConstructor(CtNewConstructor.defaultConstructor(cc));
        cc.addMethod(CtMethod.make("public void setName(String n) { this.name = n; }", cc));
        cc.addMethod(CtMethod.make("public String getName() { return this.name; }", cc));

        CtMethod hello = CtMethod.make(
                "public String hello(String who) { return \"hello, \" + who + \", I am \" + this.name; }", cc);
        cc.addMethod(hello);

        // ---------- 2. 用源码片段做增强（必须在 toClass() 之前，之后类就冻结了）----------
        hello.insertBefore("System.out.println(\"[trace] -> hello(\" + $1 + \") on \" + this.name);");
        hello.insertAfter("System.out.println(\"[trace] <- hello returns \" + $_);");

        // ---------- 3. 确认它真的是一份 class 字节 ----------
        byte[] bytes = cc.toBytecode();
        StringBuilder magic = new StringBuilder();
        for (int i = 0; i < 4; i++) magic.append(String.format("%02X", bytes[i]));
        System.out.println("class bytes = " + bytes.length + ", magic = " + magic);

        // ---------- 4. 定义进 JVM ----------
        Class<?> cls = cc.toClass();
        System.out.println("loaded = " + cls.getName() + " by " + cls.getClassLoader());

        // ---------- 5. 当普通类用（反射只是因为我手上只有 Class<?>）----------
        Object p = cls.getDeclaredConstructor().newInstance();
        cls.getMethod("setName", String.class).invoke(p, "rodya");
        System.out.println("caller prints: " + cls.getMethod("hello", String.class).invoke(p, "world"));
    }
}
