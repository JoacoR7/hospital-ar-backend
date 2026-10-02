package com.hospitalar.backend.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "user_account")
public class UserAccount extends BaseEntity {
    @Column(nullable = false, unique = true, length = 160)
    private String externalSubject;
    @Column(nullable = false, unique = true, length = 120)
    private String username;
    @Column(nullable = false, length = 160)
    private String displayName;
    @Column(nullable = false)
    private boolean enabled = true;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_role", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "role", nullable = false)
    @Enumerated(EnumType.STRING)
    private Set<Role> roles = new LinkedHashSet<>();

    protected UserAccount() {}

    public UserAccount(String externalSubject, String username, String displayName, Set<Role> roles) {
        this.externalSubject = externalSubject;
        this.username = username;
        this.displayName = displayName;
        this.roles = new LinkedHashSet<>(roles);
    }

    public void synchronize(String username, String displayName, Set<Role> roles) {
        this.username = username;
        this.displayName = displayName;
        this.roles.clear();
        this.roles.addAll(roles);
    }

    public void synchronizeProfile(String username, String displayName) {
        this.username = username;
        this.displayName = displayName;
    }

    public void administer(String displayName, boolean enabled, Set<Role> roles) {
        this.displayName = displayName;
        this.enabled = enabled;
        this.roles.clear();
        this.roles.addAll(roles);
    }

    public String getExternalSubject() { return externalSubject; }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public boolean isEnabled() { return enabled; }
    public Set<Role> getRoles() { return Set.copyOf(roles); }
}
