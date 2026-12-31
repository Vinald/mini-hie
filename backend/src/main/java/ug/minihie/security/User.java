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
// created administratively (seeded as demo data for this project; a real
// deployment would have an admin-only user-management flow, which Stage 4
// doesn't build since it's not the part of the sector this project is
// trying to teach - see docs/DESIGN.md).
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

    protected User() {
        // required by JPA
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
}
