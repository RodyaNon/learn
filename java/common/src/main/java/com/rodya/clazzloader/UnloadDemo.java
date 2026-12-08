package com.rodya.clazzloader;

import com.rodya.spi.Greeting;

import java.lang.ref.WeakReference;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;

public class UnloadDemo {
    private static final Path OUT = Path.of("D:\\Projects\\intellij\\learn\\java\\tmp\\out");
    private static final String FQN = "com.rodya.clazzloader.v1.VersionGreeting";

    // 故意做成 static：key 永远可达，存进去的实例就永远钉住它的 Class -> ClassLoader
    private static final ThreadLocal<Object> TL = new ThreadLocal<>();

    public static void main(String[] args) throws Exception {

        System.out.println("--- A. 干净场景 ---");
        WeakReference<ClassLoader> a = touchAndDrop();
        System.out.println("gc 后 loader 被回收 : " + collect(a));   // true

        System.out.println("\n--- B. ThreadLocal 场景 ---");
        WeakReference<ClassLoader> b = touchAndKeepInThreadLocal();
        System.out.println("gc 后 loader 被回收 : " + collect(b));   // false

        TL.remove();
        System.out.println("TL.remove 之后     : " + collect(b));   // true
    }

    private static WeakReference<ClassLoader> touchAndDrop() throws Exception {
        URLClassLoader cl = new URLClassLoader(
                new URL[]{OUT.resolve("v1").toUri().toURL()},
                UnloadDemo.class.getClassLoader());

        Greeting g = (Greeting) cl.loadClass(FQN).getDeclaredConstructor().newInstance();
        g.greet("rodya");                     // 真跑一次，确保类完成初始化（静态块也执行过）
        cl.close();

        return new WeakReference<>(cl); // 方法一返回，栈帧销毁，只剩弱引用
    }

    private static WeakReference<ClassLoader> touchAndKeepInThreadLocal() throws Exception {
        URLClassLoader cl = new URLClassLoader(
                new URL[]{OUT.resolve("v1").toUri().toURL()},
                UnloadDemo.class.getClassLoader());

        Greeting g = (Greeting) cl.loadClass(FQN).getDeclaredConstructor().newInstance();
        TL.set(g);                     // 链：Thread -> ThreadLocalMap -> g -> Class -> ClassLoader
        cl.close();

        return new WeakReference<>(cl);
    }

    private static boolean collect(WeakReference<ClassLoader> ref) throws InterruptedException {
        for (int i = 0; i < 10 && ref.get() != null; i++) {
            System.gc();
            Thread.sleep(100);
        }
        return ref.get() == null;
    }
}
