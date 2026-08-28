package com.tripapp.backend.chat;

import org.mapstruct.*;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE, componentModel = MappingConstants.ComponentModel.SPRING)
public interface ChatMessageMapper {
	ChatMessage toEntity(RequestChatMessageDto requestChatMessageDto);

	RequestChatMessageDto toRequestDto(ChatMessage chatMessage);

	@BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
	ChatMessage partialUpdate(RequestChatMessageDto requestChatMessageDto, @MappingTarget ChatMessage chatMessage);

	ChatMessage toEntity(ResponseChatMessageDto responseChatMessageDto);

	@Mapping(source = "sender.providerId", target = "senderId")
	ResponseChatMessageDto toResponseDto(ChatMessage chatMessage);

	@BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)ChatMessage partialUpdate(ResponseChatMessageDto responseChatMessageDto, @MappingTarget ChatMessage chatMessage);
}