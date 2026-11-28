package com.assurcy2000.listener;

import com.assurcy2000.util.AppConfig;
import com.assurcy2000.persistence.HibernateUtil;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import org.flywaydb.core.Flyway;

/**
 * Au démarrage : migrations Flyway puis démarrage d'Hibernate. Déclaré dans web.xml en PREMIER,
 * avant ContractExpirationListener qui a besoin de la base.
 */
public class DatabaseInitListener implements ServletContextListener {

    private boolean hibernateStarted = false;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        // Flyway met le schéma à jour
        Flyway.configure()
                .dataSource(AppConfig.dbUrl(), AppConfig.dbUser(), AppConfig.dbPassword())
                .locations("classpath:db/migrations")
                .load()
                .migrate();
        HibernateUtil.getSessionFactory();
        hibernateStarted = true;
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (hibernateStarted) {
            HibernateUtil.getSessionFactory().close();
        }
    }
}