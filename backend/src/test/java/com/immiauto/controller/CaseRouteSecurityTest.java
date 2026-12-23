package com.immiauto.controller;

import com.immiauto.config.SecurityConfig;
import com.immiauto.dto.PartyPortalDto;
import com.immiauto.dto.PartyPortalItemDto;
import com.immiauto.exception.InvalidPortalLinkException;
import com.immiauto.repository.AppUserRepository;
import com.immiauto.security.ConsultantAccessService;
import com.immiauto.security.DisabledUserFilter;
import com.immiauto.security.JwtAuthoritiesConverter;
import com.immiauto.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the real security rules over the controllers that used to resolve to {@code /api/api/...}.
 * Paths exclude the {@code /api} context path, which MockMvc does not add.
 */
@WebMvcTest({PartyPortalController.class, WorkflowController.class, AutomationController.class,
        ClientPortalController.class, ChecklistController.class})
@Import({SecurityConfig.class, JwtAuthoritiesConverter.class, DisabledUserFilter.class})
class CaseRouteSecurityTest {

    private static final String ID = "00000000-0000-0000-0000-000000000001";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PartyPortalService partyPortalService;
    @MockBean
    private ClientPortalService clientPortalService;
    @MockBean
    private ChecklistService checklistService;
    @MockBean
    private AppUserRepository appUserRepository;
    @MockBean(name = "consultantAccess")
    private ConsultantAccessService consultantAccess;
    @MockBean
    private TravelHistoryService travelHistoryService;
    @MockBean
    private WorkHistoryService workHistoryService;
    @MockBean
    private RelationshipTimelineService relationshipTimelineService;
    @MockBean
    private RecruitmentService recruitmentService;
    @MockBean
    private DocumentClassificationService classificationService;
    @MockBean
    private ConsistencyCheckService consistencyCheckService;
    @MockBean
    private PoliceCertificateService policeCertificateService;
    @MockBean
    private LmiaCalculatorService lmiaCalculatorService;

    @ParameterizedTest
    @CsvSource({
            "GET,    /v1/cases/{id}/parties",
            "POST,   /v1/cases/{id}/parties",
            "PUT,    /v1/parties/{id}",
            "DELETE, /v1/parties/{id}",
            "POST,   /v1/parties/{id}/portal-link",
            "DELETE, /v1/parties/{id}/portal-link",
            "POST,   /v1/cases/{id}/client-link",
            "DELETE, /v1/cases/{id}/client-link",
            "GET,    /v1/cases/{id}/travel-history",
            "GET,    /v1/cases/{id}/physical-presence",
            "GET,    /v1/cases/{id}/work-history",
            "GET,    /v1/cases/{id}/relationship-timeline",
            "GET,    /v1/cases/{id}/recruitment-evidence",
            "GET,    /v1/cases/{id}/candidates",
            "GET,    /v1/cases/{id}/consistency-check",
            "GET,    /v1/cases/{id}/police-certificates",
            "GET,    /v1/cases/{id}/lmia-compliance",
    })
    void staffRouteNeedsALoginAndAccessToTheCase(String method, String path) throws Exception {
        String url = path.replace("{id}", ID);
        mockMvc.perform(request(HttpMethod.valueOf(method), url).contentType("application/json").content("{}"))
                .andExpect(status().isUnauthorized());

        // Signed in, but the consultant can't access this case or party.
        mockMvc.perform(request(HttpMethod.valueOf(method), url).contentType("application/json").content("{}")
                        .with(jwt()))
                .andExpect(status().isForbidden());

        when(consultantAccess.canAccessCase(UUID.fromString(ID))).thenReturn(true);
        when(consultantAccess.canAccessParty(UUID.fromString(ID))).thenReturn(true);
        mockMvc.perform(request(HttpMethod.valueOf(method), url).contentType("application/json").content("{}")
                        .with(jwt()))
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    void classifyNeedsALogin() throws Exception {
        mockMvc.perform(get("/v1/documents/classify").param("fileName", "a.pdf")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/v1/documents/classify").param("fileName", "a.pdf").with(jwt())).andExpect(status().isOk());
    }

    @Test
    void validLinkWorksWithoutALogin() throws Exception {
        when(partyPortalService.getPortal("good")).thenReturn(PartyPortalDto.builder().fullName("Jane Doe").build());
        when(partyPortalService.uploadForItem(eq("good"), any(), any())).thenReturn(new PartyPortalItemDto());

        mockMvc.perform(get("/v1/portal/good")).andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Jane Doe"))
                .andExpect(jsonPath("$.caseId").doesNotExist());
        mockMvc.perform(multipart("/v1/portal/good/items/" + ID + "/documents")
                        .file(new MockMultipartFile("file", "a.txt", "text/plain", new byte[]{1})))
                .andExpect(status().isCreated());
    }

    @Test
    void clientLinkWorksWithoutALogin() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "a.txt", "text/plain", new byte[]{1});
        mockMvc.perform(get("/v1/client-portal/good")).andExpect(status().isOk());
        mockMvc.perform(multipart("/v1/client-portal/good/items/" + ID + "/documents").file(file))
                .andExpect(status().isCreated());
        mockMvc.perform(multipart("/v1/client-portal/good/documents").file(file)).andExpect(status().isCreated());
    }

    /** Returned the whole checklist to anyone who knew a case id. */
    @Test
    void caseIdAloneNoLongerOpensTheChecklist() throws Exception {
        mockMvc.perform(get("/v1/checklist/client/" + ID)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/v1/checklist/client/" + ID).with(jwt())).andExpect(status().isNotFound());
    }

    @Test
    void refusedLinkIsForbidden() throws Exception {
        when(clientPortalService.getChecklist("bad")).thenThrow(new InvalidPortalLinkException());
        mockMvc.perform(get("/v1/client-portal/bad")).andExpect(status().isForbidden());
        when(partyPortalService.getPortal("bad")).thenThrow(new InvalidPortalLinkException());
        mockMvc.perform(get("/v1/portal/bad")).andExpect(status().isForbidden());
    }
}
