package com.assurcy2000.dto;

import com.assurcy2000.model.User;

import java.time.LocalDateTime;

/**
 * Une ligne de la liste des clients ({@code agent/clients.jsp}) : le client et son nombre de
 * contrats, qui n'est pas un champ de {@link User}.
 * <p>
 * Classe à getters (et pas un record) pour être lue par l'EL des JSP.
 */
public class ClientSummary {

    /** Client de la ligne. */
    private final User client;
    /** Nombre de contrats du client. */
    private final long contractCount;

    /**
     * Crée une ligne de la liste des clients.
     *
     * @param client        client de la ligne
     * @param contractCount nombre de contrats du client
     */
    public ClientSummary(User client, long contractCount) {
        this.client = client;
        this.contractCount = contractCount;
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
    /** @return date de création du compte */
    public LocalDateTime getCreatedAt() { return client.getCreatedAt(); }
    /** @return nombre de contrats du client */
    public long getContractCount() { return contractCount; }
}
