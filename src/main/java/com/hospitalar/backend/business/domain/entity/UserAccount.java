package com.hospitalar.backend.business.domain.entity;

import com.hospitalar.backend.business.domain.enumeration.Role;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Getter
@Setter
@NoArgsConstructor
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

    public UserAccount(String externalSubject, String username, String displayName, Set<Role> roles) {
        this.externalSubject = externalSubject;
        this.username = username;
        this.displayName = displayName;
        this.roles = new LinkedHashSet<>(roles);
    }
}
