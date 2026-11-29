package com.assurcy2000.dao.jdbc;

import com.assurcy2000.model.Role;
import com.assurcy2000.model.enums.ClaimStatus;
import com.assurcy2000.model.enums.ContractStatus;
import com.assurcy2000.model.enums.PaymentStatus;
import com.assurcy2000.persistence.HibernateUtil;
import org.hibernate.Session;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Statistiques calculées en SQL (agrégats, regroupements par mois) sur la connexion JDBC de la session
 * Hibernate courante : toutes les requêtes d'un tableau de bord passent par la même connexion,
 * dans la transaction ouverte par {@code StatsService}. Appeler ce DAO hors transaction lève une erreur Hibernate.
 * <p>
 * Les statuts ne sont jamais écrits en dur dans le SQL : ils sont passés en paramètres (?) à partir des enums,
 * stockés en base sous leur nom ({@code @Enumerated(EnumType.STRING)}). Renommer une valeur d'enum ne peut donc pas
 * fausser une statistique sans que personne ne s'en aperçoive.
 */
public class StatsJdbcDao {

    /**
     * @return la somme des primes des contrats actifs (0 s'il n'y en a aucun)
     */
    public BigDecimal activePremiums() {
        return scalar("SELECT COALESCE(SUM(prime), 0) FROM contrat WHERE statut = ?", ContractStatus.ACTIF);
    }

    /**
     * @return la somme des paiements effectués (0 s'il n'y en a aucun)
     */
    public BigDecimal paymentsReceived() {
        return scalar("SELECT COALESCE(SUM(montant), 0) FROM paiement WHERE statut = ?", PaymentStatus.EFFECTUE);
    }

    /**
     * @return la somme des montants indemnisés (0 s'il n'y en a aucun)
     */
    public BigDecimal indemnitiesPaid() {
        return scalar("SELECT COALESCE(SUM(montant_indemnise), 0) FROM sinistre WHERE statut = ?", ClaimStatus.INDEMNISE);
    }

    /**
     * @return le nombre de clients inscrits ces 30 derniers jours
     */
    public long newClients() {
        return scalar("SELECT COUNT(*) FROM utilisateur u JOIN role r ON r.id = u.role_id "
                + "WHERE r.nom = ? AND u.date_creation >= DATE_SUB(NOW(), INTERVAL 30 DAY)", Role.CLIENT).longValue();
    }

    /**
     * Délai moyen entre la déclaration et l'indemnisation des sinistres indemnisés.
     *
     * @return le délai moyen en jours, ou {@code null} si aucun sinistre n'est indemnisé
     */
    public BigDecimal averageProcessingDays() {
        return scalar("SELECT AVG(GREATEST(0, DATEDIFF(date_indemnisation, DATE(date_declaration)))) "
                + "FROM sinistre WHERE statut = ? AND date_indemnisation IS NOT NULL", ClaimStatus.INDEMNISE);
    }

    /**
     * Nombre de clients ayant au moins un contrat en cours ({@code ContractStatus.IN_FORCE}), par type d'assurance.
     *
     * @return nom du type → nombre de clients, trié par nom ; un type sans client vaut 0
     */
    public Map<String, Long> clientsByType() {
        Object[] inForce = ContractStatus.IN_FORCE.toArray();
        return map("SELECT t.nom, COUNT(DISTINCT c.client_id) FROM type_assurance t "
                + "LEFT JOIN contrat c ON c.type_assurance_id = t.id AND c.statut IN (" + placeholders(inForce.length) + ") "
                + "GROUP BY t.id, t.nom ORDER BY t.nom", rs -> rs.getLong(2), inForce);
    }

    /**
     * Paiements effectués, regroupés par mois de paiement.
     *
     * @return mois ({@code AAAA-MM}) → somme encaissée, du plus ancien au plus récent
     */
    public Map<String, BigDecimal> revenueByMonth() {
        return map("SELECT DATE_FORMAT(date_paiement, '%Y-%m') AS mois, SUM(montant) "
                + "FROM paiement WHERE statut = ? AND date_paiement IS NOT NULL "
                + "GROUP BY mois ORDER BY mois", rs -> rs.getBigDecimal(2), PaymentStatus.EFFECTUE);
    }

    /**
     * Indemnisations versées, regroupées par mois d'indemnisation.
     *
     * @return mois ({@code AAAA-MM}) → somme indemnisée, du plus ancien au plus récent
     */
    public Map<String, BigDecimal> indemnitiesByMonth() {
        return map("SELECT DATE_FORMAT(date_indemnisation, '%Y-%m') AS mois, SUM(montant_indemnise) "
                + "FROM sinistre WHERE statut = ? AND date_indemnisation IS NOT NULL "
                + "GROUP BY mois ORDER BY mois", rs -> rs.getBigDecimal(2), ClaimStatus.INDEMNISE);
    }

    /**
     * Contrats qui commencent chaque mois, sans ceux encore en attente (pas encore souscrits).
     *
     * @return mois ({@code AAAA-MM}) → nombre de contrats, du plus ancien au plus récent
     */
    public Map<String, Long> contractsByMonth() {
        return map("SELECT DATE_FORMAT(date_debut, '%Y-%m') AS mois, COUNT(*) "
                + "FROM contrat WHERE statut <> ? GROUP BY mois ORDER BY mois", rs -> rs.getLong(2), ContractStatus.EN_ATTENTE);
    }

    /**
     * Lit la valeur d'une ligne du résultat (deuxième colonne d'un regroupement).
     *
     * @param <V> type de la valeur lue
     */
    @FunctionalInterface
    private interface ValueReader<V> { V read(ResultSet rs) throws SQLException; }

    /**
     * Exécute une requête qui renvoie des couples (clé, valeur) : la première colonne sert
     * de clé, la valeur est lue par {@code value}.
     *
     * @param sql    requête SQL avec des paramètres {@code ?}
     * @param value  lecture de la valeur de chaque ligne
     * @param params valeurs des paramètres, dans l'ordre
     * @param <V>    type des valeurs
     * @return clé → valeur, dans l'ordre renvoyé par la requête
     */
    private <V> Map<String, V> map(String sql, ValueReader<V> value, Object... params) {
        return session().doReturningWork(conn -> {
            Map<String, V> result = new LinkedHashMap<>();
            try (PreparedStatement st = prepare(conn, sql, params); ResultSet rs = st.executeQuery()) {
                while (rs.next()) result.put(rs.getString(1), value.read(rs));
            }
            return result;
        });
    }

    /**
     * Exécute une requête qui renvoie une seule valeur numérique.
     *
     * @param sql    requête SQL avec des paramètres {@code ?}
     * @param params valeurs des paramètres, dans l'ordre
     * @return la valeur de la première colonne ({@code null} si elle vaut NULL en base),
     *         ou 0 si la requête ne renvoie aucune ligne
     */
    private BigDecimal scalar(String sql, Object... params) {
        return session().doReturningWork(conn -> {
            try (PreparedStatement st = prepare(conn, sql, params); ResultSet rs = st.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        });
    }

    /**
     * Prépare une requête et remplit ses paramètres ; un enum est passé sous son nom, comme il
     * est stocké en base.
     *
     * @param conn   connexion JDBC de la session courante
     * @param sql    requête SQL avec des paramètres {@code ?}
     * @param params valeurs des paramètres, dans l'ordre
     * @return la requête préparée (à fermer par l'appelant)
     * @throws SQLException si la requête ne peut pas être préparée
     */
    private static PreparedStatement prepare(java.sql.Connection conn, String sql, Object... params) throws SQLException {
        PreparedStatement st = conn.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            st.setObject(i + 1, p instanceof Enum<?> e ? e.name() : p);
        }
        return st;
    }

    /**
     * Construit la liste de paramètres d'une clause {@code IN}.
     *
     * @param n nombre de valeurs
     * @return {@code "?, ?, ?"} pour {@code n = 3}
     */
    private static String placeholders(int n) {
        return String.join(", ", Collections.nCopies(n, "?"));
    }

    /**
     * Session de la transaction en cours (celle ouverte par {@code StatsService}), comme les DAO Hibernate.
     *
     * @return la session Hibernate courante
     */
    private static Session session() {
        return HibernateUtil.getSessionFactory().getCurrentSession();
    }
}
