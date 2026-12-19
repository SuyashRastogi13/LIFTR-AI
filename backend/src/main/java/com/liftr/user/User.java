package com.liftr.user;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

/**
 * JPA entity: one object = one row in the "users" table.
 * Entities stay inside the backend; the API returns DTOs instead,
 * so the password hash can never leak into a response.
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role = Role.USER;

    /** Monthly data PDF by email: null = not asked yet, true = yes, false = no. */
    @Column(name = "monthly_export")
    private Boolean monthlyExport;

    /** False after "Unsubscribe" or turning emails off in Settings. Password resets still go out. */
    @Column(name = "email_updates", nullable = false)
    private boolean emailUpdates = true;

    /** Set only for guest-mode accounts: when they are deleted. */
    @Column(name = "guest_expires_at")
    private Instant guestExpiresAt;

    public boolean isGuest() {
        return guestExpiresAt != null;
    }

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public User(String email, String passwordHash, String fullName) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
    }
}
