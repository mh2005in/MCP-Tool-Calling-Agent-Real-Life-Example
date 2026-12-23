package com.immiauto.dto;

import lombok.*;

import java.time.Instant;
import java.util.List;

/** What an outside party sees without a login: no case id, contact details or staff notes on the party. */
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class PartyPortalDto {
    private String partyType;
    private String fullName;
    private String organization;
    private Instant linkExpiresAt;
    private List<PartyPortalItemDto> items;
}
