package com.example.odata.config;

import com.example.odata.edm.DemoEdmProvider;
import com.example.odata.processor.DemoEntityCollectionProcessor;
import com.example.odata.processor.DemoEntityProcessor;
import com.example.odata.processor.DemoPrimitiveProcessor;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.apache.olingo.server.api.OData;
import org.apache.olingo.server.api.ODataHttpHandler;
import org.apache.olingo.server.api.ServiceMetadata;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.util.ArrayList;

@Configuration
@RequiredArgsConstructor
public class ODataServletConfig {

    private final ApplicationContext context;

    @Bean
    public ServletRegistrationBean<HttpServlet> odataServlet() {
        HttpServlet servlet = new HttpServlet() {
            @Override
            protected void service(HttpServletRequest req, HttpServletResponse resp)
                    throws ServletException, IOException {
                try {
                    OData odata = OData.newInstance();
                    ServiceMetadata edm = odata.createServiceMetadata(
                            context.getBean(DemoEdmProvider.class),
                            new ArrayList<>());
                    ODataHttpHandler handler = odata.createHandler(edm);
                    handler.register(context.getBean(DemoEntityCollectionProcessor.class));
                    handler.register(context.getBean(DemoEntityProcessor.class));
                    handler.register(context.getBean(DemoPrimitiveProcessor.class));
                    handler.process(req, resp);
                } catch (RuntimeException e) {
                    throw new ServletException(e);
                }
            }
        };

        ServletRegistrationBean<HttpServlet> registration =
                new ServletRegistrationBean<>(servlet, "/odata/*");
        registration.setName("ODataServlet");
        return registration;
    }
}
