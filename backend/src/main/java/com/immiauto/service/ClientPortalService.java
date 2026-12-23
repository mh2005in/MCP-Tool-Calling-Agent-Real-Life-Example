package com.immiauto.service;

import com.immiauto.dto.ClientChecklistItemDto;
import com.immiauto.dto.ClientChecklistResponse;
import com.immiauto.dto.DocumentDto;
import com.immiauto.dto.PortalLinkDto;
import com.immiauto.entity.ChecklistItem;
import com.immiauto.entity.ImmigrationCase;
import com.immiauto.entity.PortalLink;
import com.immiauto.enums.DocumentStatus;
import com.immiauto.enums.PortalLinkStatus;
import com.immiauto.exception.InvalidPortalLinkException;
import com.immiauto.mapper.ChecklistItemMapper;
import com.immiauto.repository.CaseRepository;
import com.immiauto.repository.ChecklistItemRepository;
import com.immiauto.util.CommonUtil;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The client's login-free view of their own case: one link per case, scoped to that case. */
@Service
@RequiredArgsConstructor
public class ClientPortalService {

    private final CaseRepository caseRepository;
    private final ChecklistItemRepository checklistItemRepository;
    private final ChecklistService checklistService;
    private final DocumentService documentService;
    private final CommonService commonService;
    private final ChecklistItemMapper checklistItemMapper;

    @Value("${app.portal.link-validity-days:30}")
    private long linkValidityDays;

    /** Issues a new link. Replacing the stored hash invalidates the old link. */
    @Transactional
    public PortalLinkDto issueLink(UUID caseId) {
        ImmigrationCase imCase = findCase(caseId);
        PortalLink.Issued issued = PortalLink.issue(Duration.ofDays(linkValidityDays));
        imCase.setClientLink(issued.link());
        caseRepository.save(imCase);
        Instant expiresAt = issued.link().getExpiresAt();
        commonService.logAudit("Case", caseId, "CLIENT_LINK_ISSUED", "Client link expires at " + expiresAt);
        return new PortalLinkDto(issued.token(), expiresAt);
    }

    @Transactional
    public void revokeLink(UUID caseId) {
        ImmigrationCase imCase = findCase(caseId);
        PortalLink link = imCase.getClientLink();
        if (link != null && link.getRevokedAt() == null) {
            link.setRevokedAt(Instant.now());
            caseRepository.save(imCase);
            commonService.logAudit("Case", caseId, "CLIENT_LINK_REVOKED", null);
        }
    }

    @Transactional(readOnly = true)
    public ClientChecklistResponse getChecklist(String token) {
        List<ClientChecklistItemDto> items = checklistItemRepository
                .findByImmigrationCaseIdOrderBySortOrder(findByUsableLink(token).getId())
                .stream().map(checklistItemMapper::toClientDto).toList();
        return ClientChecklistResponse.builder()
                .items(items)
                .totalItems(items.size())
                .completedItems(items.stream().filter(i -> i.getStatus() == DocumentStatus.ACCEPTED).count())
                .missingItems(items.stream().filter(i -> i.getStatus() == DocumentStatus.NOT_UPLOADED).count())
                .build();
    }

    @Transactional
    public ClientChecklistItemDto uploadForItem(String token, UUID itemId, MultipartFile file) throws IOException {
        UUID caseId = findByUsableLink(token).getId();
        ChecklistItem item = checklistItemRepository.findById(itemId)
                .filter(i -> i.getImmigrationCase().getId().equals(caseId))
                .orElseThrow(() -> new EntityNotFoundException("Checklist item not found"));
        DocumentDto document = checklistService.attachUpload(item, file);
        commonService.logAudit("Case", caseId, "CLIENT_DOCUMENT_UPLOADED",
                "Document " + document.getId() + " for checklist item " + itemId);
        return checklistItemMapper.toClientDto(item);
    }

    /** Stores a file that doesn't belong to a listed item, for the consultant to sort. */
    @Transactional
    public void uploadGeneral(String token, MultipartFile file) throws IOException {
        UUID caseId = findByUsableLink(token).getId();
        DocumentDto document = documentService.uploadDocument(caseId, file, null, null);
        commonService.logAudit("Case", caseId, "CLIENT_DOCUMENT_UPLOADED", "Document " + document.getId());
    }

    private ImmigrationCase findCase(UUID caseId) {
        return caseRepository.findById(caseId).orElseThrow(() -> new EntityNotFoundException("Case not found"));
    }

    private ImmigrationCase findByUsableLink(String token) {
        return caseRepository.findByClientLinkTokenHash(CommonUtil.sha256Hex(token))
                .filter(c -> c.getClientLinkStatus() == PortalLinkStatus.ACTIVE)
                .orElseThrow(InvalidPortalLinkException::new);
    }
}
