package com.immiauto.controller;

import java.util.UUID;

import com.immiauto.constants.ApiPaths;
import com.immiauto.dto.ClientChecklistItemDto;
import com.immiauto.dto.ClientChecklistResponse;
import com.immiauto.dto.PortalLinkDto;
import com.immiauto.service.ClientPortalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * Staff manage a case's client link here. The {@code /client-portal/{token}} routes are public
 * (see SecurityConfig): there, the link token is the only credential.
 */
@RestController
@RequestMapping(ApiPaths.API_VERSION)
@RequiredArgsConstructor
public class ClientPortalController {

    private final ClientPortalService clientPortalService;

    /** Creates the client's link, replacing (and so invalidating) any earlier one. */
    @PostMapping(ApiPaths.CLIENT_LINK)
    @PreAuthorize("@consultantAccess.canAccessCase(#caseId)")
    public ResponseEntity<PortalLinkDto> issueLink(@PathVariable UUID caseId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clientPortalService.issueLink(caseId));
    }

    @DeleteMapping(ApiPaths.CLIENT_LINK)
    @PreAuthorize("@consultantAccess.canAccessCase(#caseId)")
    public ResponseEntity<Void> revokeLink(@PathVariable UUID caseId) {
        clientPortalService.revokeLink(caseId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(ApiPaths.CLIENT_PORTAL_BY_TOKEN)
    public ClientChecklistResponse getChecklist(@PathVariable String token) {
        return clientPortalService.getChecklist(token);
    }

    @PostMapping(path = ApiPaths.CLIENT_PORTAL_ITEM_UPLOAD, consumes = "multipart/form-data")
    public ResponseEntity<ClientChecklistItemDto> uploadForItem(@PathVariable String token,
                                                                @PathVariable UUID itemId,
                                                                @RequestParam("file") MultipartFile file)
            throws IOException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(clientPortalService.uploadForItem(token, itemId, file));
    }

    @PostMapping(path = ApiPaths.CLIENT_PORTAL_UPLOAD, consumes = "multipart/form-data")
    public ResponseEntity<Void> uploadGeneral(@PathVariable String token,
                                              @RequestParam("file") MultipartFile file) throws IOException {
        clientPortalService.uploadGeneral(token, file);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
