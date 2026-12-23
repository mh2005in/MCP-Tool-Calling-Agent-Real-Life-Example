package com.immiauto.mapper;

import com.immiauto.dto.PartyPortalDto;
import com.immiauto.dto.PartyPortalItemDto;
import com.immiauto.dto.PartyProfileDto;
import com.immiauto.entity.ChecklistItem;
import com.immiauto.entity.PartyProfile;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PartyProfileMapper {

    @Mapping(source = "immigrationCase.id", target = "caseId")
    @Mapping(source = "portalLink.expiresAt", target = "linkExpiresAt")
    PartyProfileDto toDto(PartyProfile entity);

    @Mapping(source = "entity.portalLink.expiresAt", target = "linkExpiresAt")
    PartyPortalDto toPortalDto(PartyProfile entity, List<ChecklistItem> items);

    PartyPortalItemDto toPortalItemDto(ChecklistItem entity);
}
