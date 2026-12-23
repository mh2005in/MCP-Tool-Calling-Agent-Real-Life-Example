package com.immiauto.dto.mcp;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * Audit event posted by the MCP server for each tool invocation. Carries references only
 * (no full prompts/responses) per the MCP audit guidance.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class McpAuditEventRequest {

    /** Keycloak subject (sub) of the user who invoked the tool. */
    private String externalSubject;

    /** Identity-provider tenant id. Unused with Keycloak, which has no tenant claim. */
    private String tenantId;

    @NotBlank(message = "toolName is required")
    private String toolName;

    /** Scope required by the tool (e.g. mcp.cases.read). */
    private String requiredScope;

    /** SUCCESS / FAILURE / FORBIDDEN. */
    @NotBlank(message = "resultStatus is required")
    private String resultStatus;

    /** Compact reference to the input (e.g. "caseId=42"), never raw PII. */
    private String inputReference;

    private String ipAddress;

    private String userAgent;
}
