package com.rodya.clazzloader;

import com.rodya.spi.Greeting;
import org.junit.jupiter.api.Test;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;

public class IsolationDemo {

    private static final Path PLUGIN_ROOT = Path.of("D:\\Projects\\intellij\\learn\\java\\tmp\\out");
    private static final String IMPL_V1 = "com.rodya.clazzloader.v1.VersionGreeting";
    private static final String IMPL_V2 = "com.rodya.clazzloader.v2.VersionGreeting";
    @Test
    public void see() throws Exception {
        ClassLoader host = IsolationDemo.class.getClassLoader();

        System.out.println("host           = " + host);
        System.out.println("host 看得到 v1  = " + canSee(host, IMPL_V1));   // false
        System.out.println("host 看得到 v2  = " + canSee(host, IMPL_V2));

        URL[] r1 = { PLUGIN_ROOT.resolve("v1").toUri().toURL() };
        URL[] r2 = { PLUGIN_ROOT.resolve("v2").toUri().toURL() };

        try (URLClassLoader l1 = new URLClassLoader(r1, host);
             URLClassLoader l2 = new URLClassLoader(r2, host)) {

            Class<?> c1 = l1.loadClass(IMPL_V1);
            Class<?> c2 = l2.loadClass(IMPL_V2);

            System.out.println("\nc1 = " + c1.getName() + "  <- " + c1.getClassLoader());
            System.out.println("c2 = " + c2.getName() + "  <- " + c2.getClassLoader());
            System.out.println("c1 == c2      = " + (c1 == c2));
            System.out.println("接口定义者    = " + c1.getInterfaces()[0].getClassLoader());

            Greeting g1 = (Greeting) c1.getDeclaredConstructor().newInstance();
            Greeting g2 = (Greeting) c2.getDeclaredConstructor().newInstance();

            System.out.println("\n" + g1.greet("rodya"));   // v1-hello #1
            System.out.println(g2.greet("rodya"));          // v2-hello #1
            System.out.println(g1.greet("rodya"));          // v1-hello #2
            System.out.println(g2.greet("rodya"));          // v2-hello #2
            System.out.println("c1.isInstance(g2) = " + c1.isInstance(g2));   // false
        }
    }

    private static boolean canSee(ClassLoader cl, String name) {
        try {
            cl.loadClass(name);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    } // false
}
