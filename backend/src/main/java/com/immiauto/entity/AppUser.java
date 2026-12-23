package com.immiauto.entity;

import com.immiauto.enums.AppRole;
import com.immiauto.enums.AppUserStatus;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Maps a Keycloak identity (external subject) to an
 * application user. Identity concerns are kept separate from the domain
 * {@link Consultant} so that clients/parties can also authenticate later.
 */
@Entity
@Table(name = "app_users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppUser extends BaseEntity {

    /** Keycloak subject (sub) - the stable external identifier. */
    @Column(name = "external_subject", nullable = false, unique = true, updatable = false)
    private String externalSubject;

    @Column(nullable = false)
    private String email;

    @Column(name = "display_name")
    private String displayName;

    /** Identity-provider tenant id. Unused with Keycloak, which has no tenant claim. */
    @Column(name = "tenant_id")
    private String tenantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AppRole role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AppUserStatus status;

    /** Link to the consultant account this user acts under (null for unlinked/client users). */
    @Column(name = "consultant_id")
    private UUID consultantId;
}
