package com.studybuddy.servlet;

import com.studybuddy.util.DBConnection;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/** Creates the database tables when the web app starts. */
@WebListener
public class AppInitializer implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        DBConnection.initSchema();
        sce.getServletContext().log("StudyBuddy database ready: " + DBConnection.url());
    }
}
