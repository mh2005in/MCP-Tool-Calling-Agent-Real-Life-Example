package com.immiauto.service;

import com.immiauto.dto.DocumentDto;
import com.immiauto.dto.PartyPortalDto;
import com.immiauto.dto.PartyPortalItemDto;
import com.immiauto.dto.PortalLinkDto;
import com.immiauto.dto.PartyProfileDto;
import com.immiauto.entity.*;
import com.immiauto.exception.InvalidPortalLinkException;
import com.immiauto.mapper.PartyProfileMapper;
import com.immiauto.repository.*;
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
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PartyPortalService {

    /**
     * Checklist categories (lower case) each kind of party may see. Matched exactly, so a category
     * that isn't listed stays hidden from outside parties. Names come from the seeded templates.
     */
    private static final Map<String, Set<String>> CATEGORIES_BY_PARTY_TYPE = Map.of(
            "HOST", Set.of("host documents", "host finances", "host financial", "host status", "invitation"),
            "SPONSOR", Set.of("identity - sponsor", "financial - sponsor", "sponsor identity",
                    "sponsor financial", "sponsor status", "sponsor documents"),
            "EMPLOYER", Set.of("job/employer", "job offer", "employer identity", "employer documents",
                    "business legitimacy", "business documents", "recruitment", "transition plan"));

    private final PartyProfileRepository partyProfileRepository;
    private final ChecklistItemRepository checklistItemRepository;
    private final CaseRepository caseRepository;
    private final ChecklistService checklistService;
    private final CommonService commonService;
    private final PartyProfileMapper partyProfileMapper;

    @Value("${app.portal.link-validity-days:30}")
    private long linkValidityDays;

    @Transactional
    public PartyProfileDto createPartyProfile(UUID caseId, PartyProfileDto dto) {
        ImmigrationCase imCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new EntityNotFoundException("Case not found"));
        PartyProfile profile = PartyProfile.builder()
                .immigrationCase(imCase)
                .partyType(dto.getPartyType())
                .fullName(dto.getFullName())
                .email(dto.getEmail())
                .phone(dto.getPhone())
                .relationship(dto.getRelationship())
                .organization(dto.getOrganization())
                .portalEnabled(dto.isPortalEnabled())
                .notes(dto.getNotes())
                .build();
        return partyProfileMapper.toDto(partyProfileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<PartyProfileDto> getPartiesForCase(UUID caseId) {
        return partyProfileRepository.findByImmigrationCaseId(caseId)
                .stream().map(partyProfileMapper::toDto).collect(Collectors.toList());
    }

    @Transactional
    public PartyProfileDto updatePartyProfile(UUID id, PartyProfileDto dto) {
        PartyProfile profile = findParty(id);
        if (dto.getFullName() != null) profile.setFullName(dto.getFullName());
        if (dto.getEmail() != null) profile.setEmail(dto.getEmail());
        if (dto.getPhone() != null) profile.setPhone(dto.getPhone());
        if (dto.getRelationship() != null) profile.setRelationship(dto.getRelationship());
        if (dto.getOrganization() != null) profile.setOrganization(dto.getOrganization());
        if (dto.getNotes() != null) profile.setNotes(dto.getNotes());
        profile.setPortalEnabled(dto.isPortalEnabled());
        return partyProfileMapper.toDto(partyProfileRepository.save(profile));
    }

    @Transactional
    public void deletePartyProfile(UUID id) {
        partyProfileRepository.deleteById(id);
    }

    /** Issues a new link and turns portal access on. Overwriting the hash invalidates the old link. */
    @Transactional
    public PortalLinkDto issueLink(UUID partyId) {
        PartyProfile profile = findParty(partyId);
        PortalLink.Issued issued = PortalLink.issue(Duration.ofDays(linkValidityDays));
        Instant expiresAt = issued.link().getExpiresAt();
        profile.setPortalLink(issued.link());
        profile.setPortalEnabled(true);
        partyProfileRepository.save(profile);
        commonService.logAudit("Party", partyId, "PORTAL_LINK_ISSUED", "Portal link expires at " + expiresAt);
        return new PortalLinkDto(issued.token(), expiresAt);
    }

    @Transactional
    public PartyProfileDto revokeLink(UUID partyId) {
        PartyProfile profile = findParty(partyId);
        PortalLink link = profile.getPortalLink();
        if (link != null && link.getRevokedAt() == null) {
            link.setRevokedAt(Instant.now());
            profile = partyProfileRepository.save(profile);
            commonService.logAudit("Party", partyId, "PORTAL_LINK_REVOKED", null);
        }
        return partyProfileMapper.toDto(profile);
    }

    @Transactional(readOnly = true)
    public PartyPortalDto getPortal(String token) {
        PartyProfile party = findByUsableLink(token);
        List<ChecklistItem> items = checklistItemRepository
                .findByImmigrationCaseIdOrderBySortOrder(party.getImmigrationCase().getId())
                .stream().filter(item -> isAssignedTo(party, item)).toList();
        return partyProfileMapper.toPortalDto(party, items);
    }

    /** Stores an outside party's file against one of their own checklist items. */
    @Transactional
    public PartyPortalItemDto uploadForItem(String token, UUID itemId, MultipartFile file) throws IOException {
        PartyProfile party = findByUsableLink(token);
        UUID caseId = party.getImmigrationCase().getId();
        // One answer for missing, other-case and other-party items, so item ids can't be probed.
        ChecklistItem item = checklistItemRepository.findById(itemId)
                .filter(i -> i.getImmigrationCase().getId().equals(caseId) && isAssignedTo(party, i))
                .orElseThrow(() -> new EntityNotFoundException("Checklist item not found"));
        DocumentDto document = checklistService.attachUpload(item, file);
        commonService.logAudit("Party", party.getId(), "PORTAL_DOCUMENT_UPLOADED",
                "Document " + document.getId() + " for checklist item " + itemId);
        return partyProfileMapper.toPortalItemDto(item);
    }

    private PartyProfile findParty(UUID id) {
        return partyProfileRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Party not found"));
    }

    private PartyProfile findByUsableLink(String token) {
        return partyProfileRepository.findByPortalLinkTokenHash(CommonUtil.sha256Hex(token))
                .filter(PartyProfile::isLinkUsable)
                .orElseThrow(InvalidPortalLinkException::new);
    }

    /** An explicit assignment wins; otherwise the item's category decides. */
    private static boolean isAssignedTo(PartyProfile party, ChecklistItem item) {
        if (item.getAssignedParty() != null) {
            return item.getAssignedParty().equalsIgnoreCase(party.getPartyType());
        }
        return CATEGORIES_BY_PARTY_TYPE.getOrDefault(party.getPartyType(), Set.of())
                .contains(item.getCategory().trim().toLowerCase(Locale.ROOT));
    }
}
