package com.immiauto.service;

import com.immiauto.dto.ClientChecklistResponse;
import com.immiauto.dto.DocumentDto;
import com.immiauto.dto.PortalLinkDto;
import com.immiauto.entity.ChecklistItem;
import com.immiauto.entity.Document;
import com.immiauto.entity.ImmigrationCase;
import com.immiauto.enums.DocumentStatus;
import com.immiauto.enums.PortalLinkStatus;
import com.immiauto.exception.InvalidPortalLinkException;
import com.immiauto.mapper.ChecklistItemMapper;
import com.immiauto.repository.CaseRepository;
import com.immiauto.repository.ChecklistItemRepository;
import com.immiauto.repository.DocumentRepository;
import com.immiauto.util.CommonUtil;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ClientPortalServiceTest {

    private final CaseRepository cases = mock(CaseRepository.class);
    private final ChecklistItemRepository items = mock(ChecklistItemRepository.class);
    private final DocumentRepository documents = mock(DocumentRepository.class);
    private final DocumentService documentService = mock(DocumentService.class);
    private final ChecklistItemMapper mapper = Mappers.getMapper(ChecklistItemMapper.class);
    private final ClientPortalService service = new ClientPortalService(cases, items,
            new ChecklistService(items, cases, documents, documentService, mapper),
            documentService, mock(CommonService.class), mapper);

    private final MockMultipartFile file = new MockMultipartFile("file", "a.txt", "text/plain", "x".getBytes());
    private final ImmigrationCase imCase = caseWithId();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "linkValidityDays", 30L);
        when(cases.findById(imCase.getId())).thenReturn(Optional.of(imCase));
        when(cases.findByClientLinkTokenHash(any())).thenAnswer(call -> Optional.of(imCase)
                .filter(c -> c.getClientLink() != null && call.getArgument(0).equals(c.getClientLink().getTokenHash())));
    }

    @Test
    void issuedLinkShowsTheChecklistWithoutTheReviewNote() {
        PortalLinkDto link = service.issueLink(imCase.getId());
        ChecklistItem accepted = item(imCase, DocumentStatus.ACCEPTED);
        accepted.setConsultantReviewNote("private note");
        ChecklistItem missing = item(imCase, DocumentStatus.NOT_UPLOADED);
        when(items.findByImmigrationCaseIdOrderBySortOrder(imCase.getId())).thenReturn(List.of(accepted, missing));

        ClientChecklistResponse checklist = service.getChecklist(link.getToken());

        assertThat(imCase.getClientLink().getTokenHash()).isEqualTo(CommonUtil.sha256Hex(link.getToken()));
        assertThat(checklist.getTotalItems()).isEqualTo(2);
        assertThat(checklist.getCompletedItems()).isEqualTo(1);
        assertThat(checklist.getMissingItems()).isEqualTo(1);
        assertThat(checklist.toString()).doesNotContain("private note").doesNotContain(imCase.getId().toString());
    }

    @Test
    void expiredLinkIsRefused() {
        String token = service.issueLink(imCase.getId()).getToken();
        imCase.getClientLink().setExpiresAt(Instant.now().minusSeconds(1));
        assertRefused(token);
    }

    @Test
    void revokedLinkIsRefused() {
        String token = service.issueLink(imCase.getId()).getToken();
        service.revokeLink(imCase.getId());
        assertThat(imCase.getClientLinkStatus()).isEqualTo(PortalLinkStatus.REVOKED);
        assertRefused(token);
    }

    @Test
    void replacedAndUnknownLinksAndCaseIdsAreRefused() {
        String oldToken = service.issueLink(imCase.getId()).getToken();
        service.issueLink(imCase.getId());
        assertRefused(oldToken);
        assertRefused("no-such-token");
        assertRefused(imCase.getId().toString());
    }

    @Test
    void uploadIsStoredAgainstTheItem() throws Exception {
        String token = service.issueLink(imCase.getId()).getToken();
        ChecklistItem item = item(imCase, DocumentStatus.REJECTED);
        UUID documentId = UUID.randomUUID();
        Document stored = new Document();
        when(documentService.uploadDocument(imCase.getId(), file, "Identity", "Passport"))
                .thenReturn(DocumentDto.builder().id(documentId).build());
        when(documents.getReferenceById(documentId)).thenReturn(stored);

        assertThat(service.uploadForItem(token, item.getId(), file).getStatus()).isEqualTo(DocumentStatus.UPLOADED);
        assertThat(item.getLinkedDocument()).isSameAs(stored);
    }

    @Test
    void uploadIsRefusedForAnotherCaseOrAnAcceptedItem() {
        String token = service.issueLink(imCase.getId()).getToken();
        ChecklistItem otherCase = item(caseWithId(), DocumentStatus.NOT_UPLOADED);
        ChecklistItem accepted = item(imCase, DocumentStatus.ACCEPTED);

        assertThatThrownBy(() -> service.uploadForItem(token, otherCase.getId(), file))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> service.uploadForItem(token, accepted.getId(), file))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(documentService);
    }

    @Test
    void generalUploadGoesToTheLinksOwnCase() throws Exception {
        String token = service.issueLink(imCase.getId()).getToken();
        when(documentService.uploadDocument(imCase.getId(), file, null, null))
                .thenReturn(DocumentDto.builder().id(UUID.randomUUID()).build());
        service.uploadGeneral(token, file);
        verify(documentService).uploadDocument(imCase.getId(), file, null, null);
    }

    private void assertRefused(String token) {
        ChecklistItem item = item(imCase, DocumentStatus.NOT_UPLOADED);
        assertThatThrownBy(() -> service.getChecklist(token)).isInstanceOf(InvalidPortalLinkException.class);
        assertThatThrownBy(() -> service.uploadForItem(token, item.getId(), file))
                .isInstanceOf(InvalidPortalLinkException.class);
        assertThatThrownBy(() -> service.uploadGeneral(token, file)).isInstanceOf(InvalidPortalLinkException.class);
        verifyNoInteractions(documentService);
    }

    private static ImmigrationCase caseWithId() {
        ImmigrationCase c = new ImmigrationCase();
        c.setId(UUID.randomUUID());
        return c;
    }

    private ChecklistItem item(ImmigrationCase owner, DocumentStatus status) {
        ChecklistItem item = ChecklistItem.builder().immigrationCase(owner).category("Identity")
                .documentName("Passport").status(status).build();
        item.setId(UUID.randomUUID());
        when(items.findById(item.getId())).thenReturn(Optional.of(item));
        return item;
    }
}
