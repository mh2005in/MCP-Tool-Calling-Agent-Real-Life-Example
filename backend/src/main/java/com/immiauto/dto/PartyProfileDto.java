package com.immiauto.dto;

import com.immiauto.enums.PortalLinkStatus;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class PartyProfileDto {
    private UUID id;
    private UUID caseId;
    private String partyType;
    private String fullName;
    private String email;
    private String phone;
    private String relationship;
    private String organization;
    private boolean portalEnabled;
    private PortalLinkStatus linkStatus;
    private Instant linkExpiresAt;
    private String notes;
}
