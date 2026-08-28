package com.tripapp.backend.chat;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ChatroomRepository extends JpaRepository<Chatroom, UUID> {

	Optional<Chatroom> findByUser1_ProviderIdAndUser2_ProviderId(String userId1, String userId2);

	@Query("SELECT c FROM Chatroom c WHERE c.user1.providerId = :providerId OR c.user2.providerId = :providerId")
	List<Chatroom> findAllByParticipant(String providerId);


}