package com.immiauto.controller;

import java.util.UUID;

import com.immiauto.constants.ApiPaths;
import com.immiauto.dto.PartyPortalDto;
import com.immiauto.dto.PartyPortalItemDto;
import com.immiauto.dto.PortalLinkDto;
import com.immiauto.dto.PartyProfileDto;
import com.immiauto.service.PartyPortalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

/**
 * Staff manage a case's parties and their links here. Only the two {@code /portal/{token}} routes
 * are public (see SecurityConfig): there, the link token is the only credential.
 */
@RestController
@RequestMapping(ApiPaths.API_VERSION)
@RequiredArgsConstructor
public class PartyPortalController {

    private final PartyPortalService partyPortalService;

    @PostMapping(ApiPaths.PARTIES_BY_CASE)
    @PreAuthorize("@consultantAccess.canAccessCase(#caseId)")
    public PartyProfileDto createParty(@PathVariable UUID caseId,
                                        @RequestBody PartyProfileDto dto) {
        return partyPortalService.createPartyProfile(caseId, dto);
    }

    @GetMapping(ApiPaths.PARTIES_BY_CASE)
    @PreAuthorize("@consultantAccess.canAccessCase(#caseId)")
    public List<PartyProfileDto> getParties(@PathVariable UUID caseId) {
        return partyPortalService.getPartiesForCase(caseId);
    }

    @PutMapping(ApiPaths.PARTY_BY_ID)
    @PreAuthorize("@consultantAccess.canAccessParty(#partyId)")
    public PartyProfileDto updateParty(@PathVariable UUID partyId,
                                        @RequestBody PartyProfileDto dto) {
        return partyPortalService.updatePartyProfile(partyId, dto);
    }

    @DeleteMapping(ApiPaths.PARTY_BY_ID)
    @PreAuthorize("@consultantAccess.canAccessParty(#partyId)")
    public ResponseEntity<Void> deleteParty(@PathVariable UUID partyId) {
        partyPortalService.deletePartyProfile(partyId);
        return ResponseEntity.noContent().build();
    }

    /** Creates the party's link, replacing (and so invalidating) any earlier one. */
    @PostMapping(ApiPaths.PARTY_PORTAL_LINK)
    @PreAuthorize("@consultantAccess.canAccessParty(#partyId)")
    public ResponseEntity<PortalLinkDto> issueLink(@PathVariable UUID partyId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(partyPortalService.issueLink(partyId));
    }

    @DeleteMapping(ApiPaths.PARTY_PORTAL_LINK)
    @PreAuthorize("@consultantAccess.canAccessParty(#partyId)")
    public PartyProfileDto revokeLink(@PathVariable UUID partyId) {
        return partyPortalService.revokeLink(partyId);
    }

    @GetMapping(ApiPaths.PORTAL_BY_TOKEN)
    public PartyPortalDto getPortalByToken(@PathVariable String token) {
        return partyPortalService.getPortal(token);
    }

    @PostMapping(path = ApiPaths.PORTAL_ITEM_UPLOAD, consumes = "multipart/form-data")
    public ResponseEntity<PartyPortalItemDto> uploadPortalDocument(@PathVariable String token,
                                                                   @PathVariable UUID itemId,
                                                                   @RequestParam("file") MultipartFile file)
            throws IOException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(partyPortalService.uploadForItem(token, itemId, file));
    }
}
