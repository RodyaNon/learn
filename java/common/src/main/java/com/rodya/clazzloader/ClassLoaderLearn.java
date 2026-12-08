package com.rodya.clazzloader;

import com.rodya.spi.Greeting;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
public class ClassLoaderLearn {

    private static final Path JAR = Path.of("D:\\Projects\\intellij\\learn\\java\\common\\src\\main\\resources\\plugin.jar");

    public static void main(String[] args) throws Exception {
        if (Files.notExists(JAR)) {
            System.out.println("找不到 jar");
            return;
        }

        ClassLoader app = ClassLoaderLearn.class.getClassLoader();
        System.out.println("jar        : " + JAR);
        System.out.println("应用加载器 : " + app);
        System.out.println();

        try (URLClassLoader cl = new URLClassLoader(new URL[]{JAR.toUri().toURL()}, app)) {
            System.out.println( "URLClassLoader 其父加载器为:  " + cl );
            System.out.println( "URLClassLoader 其class文件加载器:  " +URLClassLoader.class.getClassLoader());
            Class<?> c1 = cl.loadClass("com.rodya.spi.CnGreeting");
            System.out.println("内部已存在的 loader : " + c1.getClassLoader());
            Greeting g1 = (Greeting) c1.getDeclaredConstructor().newInstance();
            System.out.println(g1.greet("rodya"));
            System.out.println();

            Class<?> c2 = cl.loadClass("com.rodya.plugin.JarGreeting");
            System.out.println("jar里的 loader : " + c2.getClassLoader());
            System.out.println("    接口来自   : " + c2.getInterfaces()[0].getClassLoader());
            Greeting g2 = (Greeting) c2.getDeclaredConstructor().newInstance();
            System.out.println("   " + g2.greet("rodya"));
        }
    }

    @Test
    public void name() throws MalformedURLException, ClassNotFoundException, NoSuchMethodException, InvocationTargetException, InstantiationException, IllegalAccessException {
        ClassLoader app = ClassLoaderLearn.class.getClassLoader();
        URLClassLoader a = new URLClassLoader(new URL[]{JAR.toUri().toURL()}, app);
        URLClassLoader b = new URLClassLoader(new URL[]{JAR.toUri().toURL()}, app);
        Class<?> ca = a.loadClass("com.rodya.plugin.JarGreeting");
        Class<?> cb = b.loadClass("com.rodya.plugin.JarGreeting");
        System.out.println(Thread.currentThread().getContextClassLoader());

        System.out.println("1 : " + a);
        System.out.println("2 : " + b);
        System.out.println("1 : " + ca);
        System.out.println("2 : " + cb );

        Greeting g2 = (Greeting) cb.getDeclaredConstructor().newInstance();
        System.out.println(" "+g2);
        System.out.println("1 : " + ca.getClassLoader());
        System.out.println("2 : " + cb.getClassLoader() + (ca == cb));

    }

    @Test
    public void name2() throws IOException, ClassNotFoundException, NoSuchMethodException {
        ClassLoader app = ClassLoaderLearn.class.getClassLoader();
        URLClassLoader plugin = new URLClassLoader(new URL[]{JAR.toUri().toURL()}, app);
        ClassLoader old = Thread.currentThread().getContextClassLoader();

        try {
            System.out.println("默认 TCCL = " + old);          // app

            // A. 走调用者 loader：jar 里的类看不见
            System.out.println("[A] 单参 Class.forName");
            try {
                Class.forName("com.rodya.plugin.JarGreeting");
                System.out.println("  竟然找到了");
            } catch (ClassNotFoundException e) {
                System.out.println("  CNFE: " + e.getMessage());
            }

            // B. 同一个类，把 loader 从"语法位置"换成"线程上下文"
            Thread.currentThread().setContextClassLoader(plugin);
            System.out.println("[B] 三参 Class.forName(..., TCCL)");
            Class<?> c = Class.forName("com.rodya.plugin.JarGreeting", true,
                    Thread.currentThread().getContextClassLoader());
            System.out.println("  defining loader = " + c.getClassLoader());   // plugin，不是 app
            System.out.println("  接口 Greeting 来自 = "
                    + c.getInterfaces()[0].getClassLoader());                  // app
            System.out.println("  greet() = "
                    + ((Greeting) c.getDeclaredConstructor().newInstance()).greet("rodya"));
        } catch (Exception e) {
        } finally {
            Thread.currentThread().setContextClassLoader(old);
            plugin.close();
        }
    }
}
