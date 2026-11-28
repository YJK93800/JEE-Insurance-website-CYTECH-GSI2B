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
 * dans la transaction ouverte par StatsService. Appeler ce DAO hors transaction lève une erreur Hibernate.
 *
 * Les statuts ne sont jamais écrits en dur dans le SQL : ils sont passés en paramètres (?) à partir des enums,
 * stockés en base sous leur nom (@Enumerated(EnumType.STRING)). Renommer une valeur d'enum ne peut donc pas
 * fausser une statistique sans que personne ne s'en aperçoive.
 */
public class StatsJdbcDao {

    public BigDecimal activePremiums() {
        return scalar("SELECT COALESCE(SUM(prime), 0) FROM contrat WHERE statut = ?", ContractStatus.ACTIF);
    }

    public BigDecimal paymentsReceived() {
        return scalar("SELECT COALESCE(SUM(montant), 0) FROM paiement WHERE statut = ?", PaymentStatus.EFFECTUE);
    }

    public BigDecimal indemnitiesPaid() {
        return scalar("SELECT COALESCE(SUM(montant_indemnise), 0) FROM sinistre WHERE statut = ?", ClaimStatus.INDEMNISE);
    }

    public long newClients() {
        return scalar("SELECT COUNT(*) FROM utilisateur u JOIN role r ON r.id = u.role_id "
                + "WHERE r.nom = ? AND u.date_creation >= DATE_SUB(NOW(), INTERVAL 30 DAY)", Role.CLIENT).longValue();
    }

    /** Délai moyen déclaration → indemnisation, en jours ; null si aucun sinistre indemnisé. */
    public BigDecimal averageProcessingDays() {
        return scalar("SELECT AVG(GREATEST(0, DATEDIFF(date_indemnisation, DATE(date_declaration)))) "
                + "FROM sinistre WHERE statut = ? AND date_indemnisation IS NOT NULL", ClaimStatus.INDEMNISE);
    }

    /** Nombre de clients ayant au moins un contrat en cours (ContractStatus.IN_FORCE), par type d'assurance. */
    public Map<String, Long> clientsByType() {
        Object[] inForce = ContractStatus.IN_FORCE.toArray();
        return map("SELECT t.nom, COUNT(DISTINCT c.client_id) FROM type_assurance t "
                + "LEFT JOIN contrat c ON c.type_assurance_id = t.id AND c.statut IN (" + placeholders(inForce.length) + ") "
                + "GROUP BY t.id, t.nom ORDER BY t.nom", rs -> rs.getLong(2), inForce);
    }

    public Map<String, BigDecimal> revenueByMonth() {
        return map("SELECT DATE_FORMAT(date_paiement, '%Y-%m') AS mois, SUM(montant) "
                + "FROM paiement WHERE statut = ? AND date_paiement IS NOT NULL "
                + "GROUP BY mois ORDER BY mois", rs -> rs.getBigDecimal(2), PaymentStatus.EFFECTUE);
    }

    public Map<String, BigDecimal> indemnitiesByMonth() {
        return map("SELECT DATE_FORMAT(date_indemnisation, '%Y-%m') AS mois, SUM(montant_indemnise) "
                + "FROM sinistre WHERE statut = ? AND date_indemnisation IS NOT NULL "
                + "GROUP BY mois ORDER BY mois", rs -> rs.getBigDecimal(2), ClaimStatus.INDEMNISE);
    }

    /** Contrats qui commencent chaque mois, sans ceux encore en attente (pas encore souscrits). */
    public Map<String, Long> contractsByMonth() {
        return map("SELECT DATE_FORMAT(date_debut, '%Y-%m') AS mois, COUNT(*) "
                + "FROM contrat WHERE statut <> ? GROUP BY mois ORDER BY mois", rs -> rs.getLong(2), ContractStatus.EN_ATTENTE);
    }

    @FunctionalInterface
    private interface ValueReader<V> { V read(ResultSet rs) throws SQLException; }

    private <V> Map<String, V> map(String sql, ValueReader<V> value, Object... params) {
        return session().doReturningWork(conn -> {
            Map<String, V> result = new LinkedHashMap<>();
            try (PreparedStatement st = prepare(conn, sql, params); ResultSet rs = st.executeQuery()) {
                while (rs.next()) result.put(rs.getString(1), value.read(rs));
            }
            return result;
        });
    }

    private BigDecimal scalar(String sql, Object... params) {
        return session().doReturningWork(conn -> {
            try (PreparedStatement st = prepare(conn, sql, params); ResultSet rs = st.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        });
    }

    /** Requête préparée ; un enum est passé sous son nom, comme il est stocké en base. */
    private static PreparedStatement prepare(java.sql.Connection conn, String sql, Object... params) throws SQLException {
        PreparedStatement st = conn.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            st.setObject(i + 1, p instanceof Enum<?> e ? e.name() : p);
        }
        return st;
    }

    /** "?, ?, ?" pour une clause IN de n valeurs. */
    private static String placeholders(int n) {
        return String.join(", ", Collections.nCopies(n, "?"));
    }

    /** Session de la transaction en cours (celle ouverte par StatsService), comme les DAO Hibernate. */
    private static Session session() {
        return HibernateUtil.getSessionFactory().getCurrentSession();
    }
}
