package com.immiauto.service;

import com.immiauto.dto.DocumentDto;
import com.immiauto.dto.PartyPortalDto;
import com.immiauto.dto.PartyPortalItemDto;
import com.immiauto.dto.PortalLinkDto;
import com.immiauto.dto.PartyProfileDto;
import com.immiauto.entity.ChecklistItem;
import com.immiauto.entity.Document;
import com.immiauto.entity.ImmigrationCase;
import com.immiauto.entity.PartyProfile;
import com.immiauto.enums.DocumentStatus;
import com.immiauto.enums.PortalLinkStatus;
import com.immiauto.exception.InvalidPortalLinkException;
import com.immiauto.mapper.ChecklistItemMapper;
import com.immiauto.mapper.PartyProfileMapper;
import com.immiauto.repository.CaseRepository;
import com.immiauto.repository.ChecklistItemRepository;
import com.immiauto.repository.DocumentRepository;
import com.immiauto.repository.PartyProfileRepository;
import com.immiauto.util.CommonUtil;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PartyPortalServiceTest {

    private final PartyProfileRepository parties = mock(PartyProfileRepository.class);
    private final ChecklistItemRepository items = mock(ChecklistItemRepository.class);
    private final DocumentRepository documents = mock(DocumentRepository.class);
    private final DocumentService documentService = mock(DocumentService.class);
    private final PartyPortalService service = new PartyPortalService(parties, items, mock(CaseRepository.class),
            new ChecklistService(items, mock(CaseRepository.class), documents, documentService,
                    Mappers.getMapper(ChecklistItemMapper.class)),
            mock(CommonService.class), Mappers.getMapper(PartyProfileMapper.class));

    private final MockMultipartFile file = new MockMultipartFile("file", "letter.txt", "text/plain", "x".getBytes());
    private final ImmigrationCase imCase = caseWithId();
    private PartyProfile party;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "linkValidityDays", 30L);
        party = PartyProfile.builder().immigrationCase(imCase).partyType("HOST").fullName("Jane Doe")
                .email("host@example.com").notes("staff only").build();
        party.setId(UUID.randomUUID());
        when(parties.findById(party.getId())).thenReturn(Optional.of(party));
        when(parties.save(any())).thenAnswer(call -> call.getArgument(0));
        when(items.save(any())).thenAnswer(call -> call.getArgument(0));
        // Resolves by whatever hash the party currently holds, as the database would.
        when(parties.findByPortalLinkTokenHash(any())).thenAnswer(call ->
                Optional.of(party).filter(p -> p.getPortalLink() != null && call.getArgument(0).equals(p.getPortalLink().getTokenHash())));
    }

    @Test
    void issuedLinkOpensThePortalAndOnlyItsHashIsStored() {
        PortalLinkDto link = service.issueLink(party.getId());

        assertThat(party.getPortalLink().getTokenHash()).isEqualTo(CommonUtil.sha256Hex(link.getToken()))
                .isNotEqualTo(link.getToken());
        assertThat(Duration.between(Instant.now(), link.getExpiresAt())).isBetween(Duration.ofDays(29), Duration.ofDays(30));
        assertThat(service.getPortal(link.getToken()).getFullName()).isEqualTo("Jane Doe");
    }

    @Test
    void staffResponseShowsLinkStatusButNeverTheTokenOrItsHash() {
        PortalLinkDto link = service.issueLink(party.getId());
        PartyProfileDto dto = Mappers.getMapper(PartyProfileMapper.class).toDto(party);

        assertThat(dto.getLinkStatus()).isEqualTo(PortalLinkStatus.ACTIVE);
        assertThat(dto.toString()).doesNotContain(link.getToken()).doesNotContain(party.getPortalLink().getTokenHash());
    }

    @Test
    void expiredLinkIsRefusedForReadingAndUploading() {
        String token = service.issueLink(party.getId()).getToken();
        party.getPortalLink().setExpiresAt(Instant.now().minusSeconds(1));
        assertRefused(token);
    }

    @Test
    void revokedLinkIsRefusedForReadingAndUploading() {
        String token = service.issueLink(party.getId()).getToken();
        assertThat(service.revokeLink(party.getId()).getLinkStatus()).isEqualTo(PortalLinkStatus.REVOKED);
        assertRefused(token);
    }

    @Test
    void replacingALinkStopsTheOldOne() {
        String oldToken = service.issueLink(party.getId()).getToken();
        String newToken = service.issueLink(party.getId()).getToken();
        assertRefused(oldToken);
        assertThat(service.getPortal(newToken)).isNotNull();
    }

    @Test
    void linkIsRefusedWhilePortalAccessIsOff() {
        String token = service.issueLink(party.getId()).getToken();
        party.setPortalEnabled(false);
        assertRefused(token);
    }

    @Test
    void unknownLinkIsRefused() {
        assertRefused("no-such-token");
    }

    @Test
    void portalListsOnlyTheItemsForThatPartyType() {
        String token = service.issueLink(party.getId()).getToken();
        ChecklistItem explicit = item(imCase, "Other");
        explicit.setAssignedParty("HOST");
        ChecklistItem reassigned = item(imCase, "Host Documents");
        reassigned.setAssignedParty("APPLICANT");
        ChecklistItem hosts = item(imCase, "Host Documents");
        List<ChecklistItem> all = List.of(hosts, item(imCase, "Financial"), explicit, reassigned);
        when(items.findByImmigrationCaseIdOrderBySortOrder(imCase.getId())).thenReturn(all);

        PartyPortalDto portal = service.getPortal(token);

        assertThat(portal.getItems()).extracting(PartyPortalItemDto::getId)
                .containsExactly(hosts.getId(), explicit.getId());
    }

    /** The seeded sponsorship categories are "Identity - Sponsor"/"Financial - Sponsor". */
    @Test
    void sponsorSeesTheSeededSponsorCategories() {
        party.setPartyType("SPONSOR");
        String token = service.issueLink(party.getId()).getToken();
        List<ChecklistItem> all = List.of(item(imCase, "Identity - Sponsor"),
                item(imCase, "Financial - Sponsor"), item(imCase, "Identity - Applicant"));
        when(items.findByImmigrationCaseIdOrderBySortOrder(imCase.getId())).thenReturn(all);

        assertThat(service.getPortal(token).getItems()).extracting(PartyPortalItemDto::getCategory)
                .containsExactly("Identity - Sponsor", "Financial - Sponsor");
    }

    @Test
    void uploadIsStoredAgainstTheItem() throws Exception {
        String token = service.issueLink(party.getId()).getToken();
        ChecklistItem item = item(imCase, "Host Documents");
        UUID documentId = UUID.randomUUID();
        Document stored = new Document();
        when(documentService.uploadDocument(imCase.getId(), file, "Host Documents", "Letter"))
                .thenReturn(DocumentDto.builder().id(documentId).build());
        when(documents.getReferenceById(documentId)).thenReturn(stored);

        assertThat(service.uploadForItem(token, item.getId(), file).getStatus()).isEqualTo(DocumentStatus.UPLOADED);
        assertThat(item.getLinkedDocument()).isSameAs(stored);
    }

    @Test
    void uploadIsRefusedOutsideThePartysOwnItems() {
        String token = service.issueLink(party.getId()).getToken();
        for (ChecklistItem other : List.of(item(imCase, "Financial"), item(caseWithId(), "Host Documents"))) {
            assertThatThrownBy(() -> service.uploadForItem(token, other.getId(), file))
                    .isInstanceOf(EntityNotFoundException.class);
        }
        verifyNoInteractions(documentService);
    }

    @Test
    void uploadCannotReplaceAnAcceptedDocument() {
        String token = service.issueLink(party.getId()).getToken();
        ChecklistItem item = item(imCase, "Host Documents");
        item.setStatus(DocumentStatus.ACCEPTED);

        assertThatThrownBy(() -> service.uploadForItem(token, item.getId(), file))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(documentService);
    }

    private void assertRefused(String token) {
        ChecklistItem item = item(imCase, "Host Documents");
        assertThatThrownBy(() -> service.getPortal(token)).isInstanceOf(InvalidPortalLinkException.class);
        assertThatThrownBy(() -> service.uploadForItem(token, item.getId(), file))
                .isInstanceOf(InvalidPortalLinkException.class);
        verifyNoInteractions(documentService);
    }

    private static ImmigrationCase caseWithId() {
        ImmigrationCase c = new ImmigrationCase();
        c.setId(UUID.randomUUID());
        return c;
    }

    private ChecklistItem item(ImmigrationCase owner, String category) {
        ChecklistItem item = ChecklistItem.builder().immigrationCase(owner).category(category)
                .documentName("Letter").status(DocumentStatus.NOT_UPLOADED).build();
        item.setId(UUID.randomUUID());
        when(items.findById(item.getId())).thenReturn(Optional.of(item));
        return item;
    }
}
