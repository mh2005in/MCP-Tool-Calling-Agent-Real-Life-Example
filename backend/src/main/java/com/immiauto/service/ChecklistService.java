package com.immiauto.service;

import java.util.UUID;

import com.immiauto.dto.ChecklistItemDto;
import com.immiauto.dto.DocumentDto;
import com.immiauto.entity.ChecklistItem;
import com.immiauto.entity.ImmigrationCase;
import com.immiauto.enums.DocumentStatus;
import com.immiauto.mapper.ChecklistItemMapper;
import com.immiauto.repository.CaseRepository;
import com.immiauto.repository.ChecklistItemRepository;
import com.immiauto.repository.DocumentRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChecklistService {

    private final ChecklistItemRepository checklistItemRepository;
    private final CaseRepository caseRepository;
    private final DocumentRepository documentRepository;
    private final DocumentService documentService;
    private final ChecklistItemMapper checklistItemMapper;

    @Transactional
    public ChecklistItemDto addItem(UUID caseId, ChecklistItemDto dto) {
        ImmigrationCase imCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new EntityNotFoundException("Case not found"));
        ChecklistItem item = ChecklistItem.builder()
                .immigrationCase(imCase)
                .category(dto.getCategory())
                .documentName(dto.getDocumentName())
                .description(dto.getDescription())
                .status(DocumentStatus.NOT_UPLOADED)
                .required(dto.isRequired())
                .conditional(dto.isConditional())
                .conditionDescription(dto.getConditionDescription())
                .sortOrder(dto.getSortOrder())
                .build();
        return checklistItemMapper.toDto(checklistItemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<ChecklistItemDto> getChecklistForCase(UUID caseId) {
        return checklistItemRepository.findByImmigrationCaseIdOrderBySortOrder(caseId)
                .stream().map(checklistItemMapper::toDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<ChecklistItemDto> getMissingItems(UUID caseId) {
        return checklistItemRepository.findByImmigrationCaseIdAndStatus(caseId, DocumentStatus.NOT_UPLOADED)
                .stream().map(checklistItemMapper::toDto).collect(Collectors.toList());
    }

    @Transactional
    public ChecklistItemDto updateItemStatus(UUID itemId, DocumentStatus status, String reviewNote) {
        ChecklistItem item = checklistItemRepository.findById(itemId)
                .orElseThrow(() -> new EntityNotFoundException("Checklist item not found"));
        item.setStatus(status);
        if (reviewNote != null) item.setConsultantReviewNote(reviewNote);
        return checklistItemMapper.toDto(checklistItemRepository.save(item));
    }

    @Transactional
    public void deleteItem(UUID itemId) {
        checklistItemRepository.deleteById(itemId);
    }

    /** Stores a file sent through a portal link against its item. An accepted document can't be replaced. */
    @Transactional
    public DocumentDto attachUpload(ChecklistItem item, MultipartFile file) throws IOException {
        if (item.getStatus() == DocumentStatus.ACCEPTED) {
            throw new IllegalArgumentException("This document has already been accepted");
        }
        DocumentDto document = documentService.uploadDocument(
                item.getImmigrationCase().getId(), file, item.getCategory(), item.getDocumentName());
        item.setLinkedDocument(documentRepository.getReferenceById(document.getId()));
        item.setStatus(DocumentStatus.UPLOADED);
        checklistItemRepository.save(item);
        return document;
    }
}
