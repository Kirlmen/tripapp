package com.tripapp.backend.users.styles.traveler;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserTravelerStylesRepository extends JpaRepository<UserTravelerStyles, UserTravelerStylesId> {
	List<UserTravelerStyles> findAllByUser_ProviderId(String userProviderId);

	Iterable<? extends UserTravelerStylesId> id(UserTravelerStylesId id);
}
