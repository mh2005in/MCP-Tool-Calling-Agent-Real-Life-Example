package com.immiauto.dto;

import com.immiauto.enums.DocumentStatus;
import lombok.*;

import java.util.UUID;

/** A checklist item as the client sees it: no case or document ids, and no consultant review note. */
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class ClientChecklistItemDto {
    private UUID id;
    private String category;
    private String documentName;
    private String description;
    private DocumentStatus status;
    private boolean required;
    private boolean conditional;
    private String conditionDescription;
    private int sortOrder;
}
