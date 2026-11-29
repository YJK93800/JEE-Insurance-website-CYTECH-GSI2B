package com.assurcy2000.service;

import com.assurcy2000.dao.ClaimDao;
import com.assurcy2000.dao.ContractDao;
import com.assurcy2000.dao.UserDao;
import com.assurcy2000.dao.jdbc.StatsJdbcDao;
import com.assurcy2000.dto.SessionUser;
import com.assurcy2000.dto.StatsView;
import com.assurcy2000.model.Role;
import com.assurcy2000.persistence.HibernateTransactionRunner;
import com.assurcy2000.persistence.TransactionRunner;
import com.assurcy2000.security.Policy;

import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import static com.assurcy2000.security.Permission.STATS_READ;

/**
 * Statistiques de la page « Statistiques » (administrateur et agent).
 * <p>
 * Les comptages simples passent par les DAO Hibernate, les agrégats (sommes, moyennes, regroupements
 * par mois) par {@code StatsJdbcDao} ; tout est lu dans une seule transaction.
 */
public class StatsService {

    private final ContractDao contractDao;
    private final ClaimDao claimDao;
    private final UserDao userDao;
    private final StatsJdbcDao jdbcDao; // SQL direct, sur la connexion de la transaction en cours
    private final TransactionRunner tx;

    /**
     * Crée le service avec ses DAO et des transactions Hibernate.
     */
    public StatsService() {
        this(new ContractDao(), new ClaimDao(), new UserDao(), new StatsJdbcDao(), new HibernateTransactionRunner());
    }

    /**
     * Constructeur avec dépendances injectées (utilisé par les tests).
     *
     * @param contractDao DAO des contrats
     * @param claimDao    DAO des sinistres
     * @param userDao     DAO des utilisateurs
     * @param jdbcDao     DAO des statistiques en SQL
     * @param tx          exécute le code dans une transaction
     */
    public StatsService(ContractDao contractDao, ClaimDao claimDao, UserDao userDao, StatsJdbcDao jdbcDao,
                        TransactionRunner tx) {
        this.contractDao = contractDao;
        this.claimDao = claimDao;
        this.userDao = userDao;
        this.jdbcDao = jdbcDao;
        this.tx = tx;
    }

    /**
     * Calcule toutes les statistiques affichées.
     * <p>
     * Droit requis : {@code STATS_READ}.
     *
     * @param actor agent ou administrateur connecté
     * @return les statistiques
     */
    public StatsView dashboard(SessionUser actor) {
        Policy.require(actor, STATS_READ);
        return tx.inTransaction(() -> {
            var revenue = jdbcDao.revenueByMonth();
            var indemnities = jdbcDao.indemnitiesByMonth();
            var contracts = jdbcDao.contractsByMonth();
            return new StatsView(
                    userDao.countByRole(Role.CLIENT),
                    jdbcDao.newClients(),
                    jdbcDao.clientsByType(),
                    contractDao.countByStatus(),
                    claimDao.countByStatus(),
                    jdbcDao.activePremiums(),
                    jdbcDao.paymentsReceived(),
                    jdbcDao.indemnitiesPaid(),
                    jdbcDao.averageProcessingDays(),
                    mergeMonths(revenue, indemnities, contracts),
                    revenue, indemnities, contracts);
        });
    }

    /**
     * Réunit les mois de plusieurs séries, pour que les graphiques partagent le même axe.
     *
     * @param series séries indexées par mois ({@code AAAA-MM})
     * @return tous les mois présents dans au moins une série, du plus ancien au plus récent
     */
    @SafeVarargs
    static List<String> mergeMonths(Map<String, ?>... series) {
        TreeSet<String> months = new TreeSet<>();
        for (Map<String, ?> s : series) months.addAll(s.keySet());
        return List.copyOf(months);
    }
}