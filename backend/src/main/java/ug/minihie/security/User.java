package ug.minihie.security;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

// A login account. There is no self-registration endpoint - accounts are
// created by an ADMIN through UserAccountService (plus the demo accounts
// seeded by V12), the way a real deployment provisions staff accounts.
// Accounts are deactivated, never deleted, so audit log entries that name
// a user always refer to a real account.
@Entity
@Table(name = "app_user")
public class User {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID id;

    private String username;
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    private Role role;

    // Null for RECORDS_OFFICER/ADMIN - see Role's comment.
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID clinicId;

    private boolean active;

    protected User() {
        // required by JPA
    }

    public User(UUID id, String username, String passwordHash, Role role, UUID clinicId) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.clinicId = clinicId;
        this.active = true;
    }

    public UUID getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public UUID getClinicId() {
        return clinicId;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
