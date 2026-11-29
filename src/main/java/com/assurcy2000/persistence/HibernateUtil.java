package com.assurcy2000.persistence;

import com.assurcy2000.util.AppConfig;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

/**
 * Fabrique de sessions Hibernate, unique pour toute l'application.
 * <p>
 * La configuration est lue dans {@code hibernate.cfg.xml} ; l'URL, l'utilisateur et le mot de passe
 * de la base viennent de {@code AppConfig} (variables d'environnement ou {@code db.properties}),
 * pour ne pas les écrire dans le fichier XML.
 */
public final class HibernateUtil {

    /**
     * Fabrique créée au chargement de la classe (premier appel à {@link #getSessionFactory()}).
     */
    private static final SessionFactory sessionFactory = build();

    /**
     * Classe utilitaire : pas d'instance.
     */
    private HibernateUtil() { }

    /**
     * Construit la fabrique de sessions.
     *
     * @return la fabrique de sessions
     * @throws ExceptionInInitializerError si Hibernate ne peut pas démarrer (configuration ou base
     *         inaccessible) ; l'application ne peut alors pas fonctionner
     */
    private static SessionFactory build() {
        try {
            return new Configuration()
                    .configure() // lit hibernate.cfg.xml
                    .setProperty("hibernate.connection.url", AppConfig.dbUrl())
                    .setProperty("hibernate.connection.username", AppConfig.dbUser())
                    .setProperty("hibernate.connection.password", AppConfig.dbPassword())
                    .buildSessionFactory();
        } catch (Throwable e) {
            System.err.println("Failed to Initialize Hibernate : " + e);
            throw new ExceptionInInitializerError(e);
        }
    }

    /**
     * @return la fabrique de sessions de l'application
     */
    public static SessionFactory getSessionFactory() {
        return sessionFactory;
    }

    /**
     * Ferme la fabrique de sessions et ses connexions, à l'arrêt de l'application.
     */
    public static void shutdown() {
        sessionFactory.close();
    }
}