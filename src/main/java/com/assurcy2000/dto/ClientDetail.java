package com.assurcy2000.dto;

import com.assurcy2000.model.Claim;
import com.assurcy2000.model.Contract;
import com.assurcy2000.model.User;

import java.util.List;

/**
 * Fiche d'un client affichée à droite de la liste (attribut {@code "selection"} de
 * {@code agent/clients.jsp}) : ses coordonnées, ses contrats et ses sinistres, chargés dans
 * la même transaction.
 * <p>
 * Classe à getters (et pas un record) pour être lue par l'EL des JSP.
 */
public class ClientDetail {

    /** Client affiché. */
    private final User client;
    /** Contrats du client. */
    private final List<Contract> contracts;
    /** Sinistres du client. */
    private final List<Claim> claims;

    /**
     * Crée la fiche d'un client.
     *
     * @param client    client affiché
     * @param contracts contrats du client
     * @param claims    sinistres du client
     */
    public ClientDetail(User client, List<Contract> contracts, List<Claim> claims) {
        this.client = client;
        this.contracts = contracts;
        this.claims = claims;
    }

    /** @return identifiant du client */
    public Long getId() { return client.getId(); }
    /** @return prénom du client */
    public String getFirstName() { return client.getFirstName(); }
    /** @return nom du client */
    public String getLastName() { return client.getLastName(); }
    /** @return email du client */
    public String getEmail() { return client.getEmail(); }
    /** @return téléphone du client (peut être {@code null}) */
    public String getPhone() { return client.getPhone(); }
    /** @return adresse du client (peut être {@code null}) */
    public String getAddress() { return client.getAddress(); }
    /** @return contrats du client */
    public List<Contract> getContracts() { return contracts; }
    /** @return sinistres du client */
    public List<Claim> getClaims() { return claims; }
}
