package com.immiauto.dto;

import lombok.*;

import java.time.Instant;

/** Returned once, when staff create or replace a link. The token cannot be read again afterwards. */
@Getter @NoArgsConstructor @AllArgsConstructor @Builder
public class PortalLinkDto {
    private String token;
    private Instant expiresAt;
}
