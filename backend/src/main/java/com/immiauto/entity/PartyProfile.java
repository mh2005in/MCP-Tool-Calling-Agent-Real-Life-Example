package com.immiauto.entity;

import com.immiauto.enums.PortalLinkStatus;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "party_profiles")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PartyProfile extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "case_id", nullable = false)
    private ImmigrationCase immigrationCase;

    @Column(nullable = false)
    private String partyType; // HOST, SPONSOR, EMPLOYER

    @Column(nullable = false)
    private String fullName;

    @Column
    private String email;

    @Column
    private String phone;

    @Column
    private String relationship; // parent, grandparent, spouse, employer name

    @Column
    private String organization;

    @Embedded
    @AttributeOverride(name = "tokenHash", column = @Column(name = "access_token_hash"))
    @AttributeOverride(name = "expiresAt", column = @Column(name = "token_expires_at"))
    @AttributeOverride(name = "revokedAt", column = @Column(name = "token_revoked_at"))
    private PortalLink portalLink;

    @Column
    private boolean portalEnabled;

    @Column(columnDefinition = "TEXT")
    private String notes;

    public PortalLinkStatus getLinkStatus() {
        return PortalLink.statusOf(portalLink);
    }

    /** True only while the link is active and staff have portal access switched on. */
    public boolean isLinkUsable() {
        return portalEnabled && getLinkStatus() == PortalLinkStatus.ACTIVE;
    }
}
