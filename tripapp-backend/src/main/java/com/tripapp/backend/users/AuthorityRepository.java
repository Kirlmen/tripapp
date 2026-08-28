package com.tripapp.backend.users;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository for querying {@linkplain Authority} entity.
 *
 * @author Volkan Bayrak
 */
@Repository
public interface AuthorityRepository extends JpaRepository<Authority, Integer> {
}

