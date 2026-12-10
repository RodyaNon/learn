package com.rodya.spring.web;

import com.rodya.spring.Autowired;
import com.rodya.spring.Component;
import com.rodya.spring.PostConstruct;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.startup.Tomcat;
import java.io.File;

@Component
public class TomcatServer {

    @Autowired
    private DispatchServlet dispatchServlet;

    @PostConstruct
    public void start() throws LifecycleException {
        int port = 8080;
        Tomcat tomcat = new Tomcat();
        tomcat.setPort(port);
        tomcat.getConnector();

        String contextPath = "";
        String docBasePath = new File(".").getAbsolutePath();
        Context context = tomcat.addContext(contextPath,docBasePath);

        tomcat.addServlet(contextPath,"dispatchServlet", dispatchServlet);
        context.addServletMappingDecoded("/*","dispatchServlet");
        tomcat.start();
        System.out.println("tomcat start ...");
    }
}
