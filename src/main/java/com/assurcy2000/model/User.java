package com.assurcy2000.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Utilisateur de l'application (table {@code utilisateur}) : client, agent ou administrateur,
 * selon son {@link Role}.
 * <p>
 * L'email est enregistré en minuscules et sans espaces autour (voir {@code normalize}).
 */
@Entity
@Table(name = "utilisateur")
public class User {

    /** Identifiant, généré par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nom. */
    @Column(name = "nom", nullable = false, length = 80)
    private String lastName;

    /** Prénom. */
    @Column(name = "prenom", nullable = false, length = 80)
    private String firstName;

    /** Email unique, utilisé pour se connecter. */
    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    /** Hash du mot de passe (jamais le mot de passe en clair). */
    @Column(name = "mot_de_passe", nullable = false)
    private String password;

    /** Téléphone ({@code null} si non renseigné). */
    @Column(name = "telephone", length = 20)
    private String phone;

    /** Adresse ({@code null} si non renseignée). */
    @Column(name = "adresse")
    private String address;

    /** Date de naissance. */
    @Column(name = "date_naissance")
    private LocalDate birthDate;

    /** {@code false} si le compte a été désactivé par un administrateur. */
    @Column(name = "actif", nullable = false)
    private boolean active = true;

    /** Date et heure de création du compte, remplies par la base. */
    @Column(name = "date_creation", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Rôle de l'utilisateur. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    // CONSTRUCTOR

    /** Constructeur sans argument, réservé à Hibernate. */
    protected User() { }

    /**
     * Crée un utilisateur actif.
     *
     * @param firstName prénom
     * @param lastName  nom
     * @param email     email
     * @param password  hash du mot de passe
     * @param role      rôle
     */
    public User(String firstName, String lastName, String email, String password, Role role) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.password = password;
        this.role = role;
    }

    /** Avant chaque enregistrement : met l'email en minuscules et retire les espaces autour. */
    @PrePersist
    @PreUpdate
    private void normalize() {
        if (email != null) email = email.trim().toLowerCase();
    }

    /**
     * @return identifiant, généré par la base
     */
    public Long getId() { return id; }

    /**
     * @return nom
     */
    public String getLastName() { return lastName; }
    /**
     * @param lastName nom
     */
    public void setLastName(String lastName) { this.lastName = lastName; }

    /**
     * @return prénom
     */
    public String getFirstName() { return firstName; }
    /**
     * @param firstName prénom
     */
    public void setFirstName(String firstName) { this.firstName = firstName; }

    /**
     * @return email unique, utilisé pour se connecter
     */
    public String getEmail() { return email; }
    /**
     * @param email email unique, utilisé pour se connecter
     */
    public void setEmail(String email) { this.email = email; }

    /**
     * @return hash du mot de passe (jamais le mot de passe en clair)
     */
    public String getPassword() { return password; }
    /**
     * @param password hash du mot de passe (jamais le mot de passe en clair)
     */
    public void setPassword(String password) { this.password = password; }

    /**
     * @return téléphone ({@code null} si non renseigné)
     */
    public String getPhone() { return phone; }
    /**
     * @param phone téléphone ({@code null} si non renseigné)
     */
    public void setPhone(String phone) { this.phone = phone; }

    /**
     * @return adresse ({@code null} si non renseignée)
     */
    public String getAddress() { return address; }
    /**
     * @param address adresse ({@code null} si non renseignée)
     */
    public void setAddress(String address) { this.address = address; }

    /**
     * @return date de naissance
     */
    public LocalDate getBirthDate() { return birthDate; }
    /**
     * @param birthDate date de naissance
     */
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }

    /**
     * @return {@code false} si le compte a été désactivé par un administrateur
     */
    public boolean isActive() { return active; }
    /**
     * @param active {@code false} si le compte a été désactivé par un administrateur
     */
    public void setActive(boolean active) { this.active = active; }

    /**
     * @return date et heure de création du compte, remplies par la base
     */
    public LocalDateTime getCreatedAt() { return createdAt; }

    /**
     * @return rôle de l'utilisateur
     */
    public Role getRole() { return role; }

    /**
     * Le compte est-il un client (et pas un agent ou un admin) ?
     *
     * @return {@code true} si le rôle est {@link Role#CLIENT}
     */
    public boolean isClient() { return role != null && Role.CLIENT.equals(role.getName()); }
    /**
     * @param role rôle de l'utilisateur
     */
    public void setRole(Role role) { this.role = role; }

    /**
     * @return identifiant et email (jamais le mot de passe)
     */
    @Override
    public String toString() {
        return "User{id=" + id + ", email='" + email + "'}";
    }
}