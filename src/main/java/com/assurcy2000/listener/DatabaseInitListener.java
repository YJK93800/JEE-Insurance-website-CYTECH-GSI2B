package com.assurcy2000.listener;

import com.assurcy2000.util.AppConfig;
import com.assurcy2000.persistence.HibernateUtil;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import org.flywaydb.core.Flyway;

/**
 * Au démarrage : migrations Flyway puis démarrage d'Hibernate. Déclaré dans {@code web.xml} en PREMIER,
 * avant {@link ContractExpirationListener} qui a besoin de la base.
 * <p>
 * À l'arrêt : fermeture de la fabrique de sessions Hibernate et de ses connexions.
 */
public class DatabaseInitListener implements ServletContextListener {

    /**
     * {@code true} une fois Hibernate démarré : on ne le ferme à l'arrêt que s'il a bien démarré.
     */
    private boolean hibernateStarted = false;

    /**
     * Appelé par Tomcat au démarrage : met le schéma de la base à jour avec Flyway (scripts de
     * {@code db/migrations}), puis démarre Hibernate.
     * <p>
     * Si une migration échoue, l'exception empêche l'application de démarrer.
     *
     * @param sce événement de démarrage de l'application
     */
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

    /**
     * Appelé par Tomcat à l'arrêt ou au redéploiement : ferme Hibernate s'il a démarré.
     *
     * @param sce événement d'arrêt de l'application
     */
    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (hibernateStarted) {
            HibernateUtil.getSessionFactory().close();
        }
    }
}