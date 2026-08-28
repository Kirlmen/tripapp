package com.tripapp.backend.chat;

import org.mapstruct.*;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE, componentModel = MappingConstants.ComponentModel.SPRING)
public interface ChatroomMapper {

	Chatroom toEntity(ResponseChatroomDto responseChatroomDto);

	ResponseChatroomDto toDto(Chatroom chatroom);

	@BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
	Chatroom partialUpdate(ResponseChatroomDto responseChatroomDto, @MappingTarget Chatroom chatroom);
}
