package com.immiauto.entity;

import com.immiauto.enums.PortalLinkStatus;
import com.immiauto.util.CommonUtil;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.time.Duration;
import java.time.Instant;

/**
 * A login-free link that expires and can be revoked. The token is returned once by {@link #issue}
 * and only its SHA-256 hash is stored. Hibernate loads an owner that never had a link with a
 * {@code null} PortalLink, so read the status through {@link #statusOf}.
 */
@Embeddable
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class PortalLink {

    @Column
    private String tokenHash;

    @Column
    private Instant expiresAt;

    @Column
    private Instant revokedAt;

    public record Issued(PortalLink link, String token) {}

    public static Issued issue(Duration validity) {
        String token = CommonUtil.newSecureToken();
        return new Issued(new PortalLink(CommonUtil.sha256Hex(token), Instant.now().plus(validity), null), token);
    }

    public static PortalLinkStatus statusOf(PortalLink link) {
        if (link == null || link.tokenHash == null) return PortalLinkStatus.NONE;
        if (link.revokedAt != null) return PortalLinkStatus.REVOKED;
        if (link.expiresAt == null || !Instant.now().isBefore(link.expiresAt)) return PortalLinkStatus.EXPIRED;
        return PortalLinkStatus.ACTIVE;
    }
}
