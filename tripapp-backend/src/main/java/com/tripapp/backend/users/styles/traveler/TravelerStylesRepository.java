package com.tripapp.backend.users.styles.traveler;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TravelerStylesRepository extends JpaRepository<TravelerStyles, Integer> {

	List<TravelerStyles> findAllByOrderByIdAsc();
}
