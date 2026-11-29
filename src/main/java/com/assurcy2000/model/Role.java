package com.assurcy2000.model;

import jakarta.persistence.*;

/**
 * Rôle d'un utilisateur (table {@code role}) : client, agent ou administrateur.
 * <p>
 * Les noms des rôles sont aussi des constantes, utilisées dans le code et les requêtes.
 */
@Entity
@Table(name = "role")
public class Role {

    /** Nom du rôle client. */
    public static final String CLIENT = "CLIENT";
    /** Nom du rôle agent. */
    public static final String AGENT = "AGENT";
    /** Nom du rôle administrateur. */
    public static final String ADMIN = "ADMIN";

    /** Identifiant, généré par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nom du rôle ({@link #CLIENT}, {@link #AGENT} ou {@link #ADMIN}). */
    @Column(name = "nom", nullable = false, unique = true, length = 30)
    private String name;

    /** Constructeur sans argument, réservé à Hibernate. */
    protected Role() { }

    /**
     * Crée un rôle.
     *
     * @param nom nom du rôle
     */
    public Role(String nom) { this.name = nom; }

    /**
     * @return identifiant, généré par la base
     */
    public Long getId() { return id; }
    /**
     * @return nom du rôle ({@link #CLIENT}, {@link #AGENT} ou {@link #ADMIN})
     */
    public String getName() { return name; }
    /**
     * @param nom nom du rôle ({@link #CLIENT}, {@link #AGENT} ou {@link #ADMIN})
     */
    public void setName(String nom) { this.name = nom; }

    /**
     * @return le nom du rôle
     */
    @Override
    public String toString() { return name; }
}