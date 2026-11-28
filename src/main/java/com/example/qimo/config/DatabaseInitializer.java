package com.example.qimo.config;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

@WebListener
public class DatabaseInitializer implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        Database.ensureInitialized();
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
    }
}
