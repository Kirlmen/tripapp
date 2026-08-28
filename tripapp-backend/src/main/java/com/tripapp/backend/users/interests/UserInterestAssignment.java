package com.tripapp.backend.users.interests;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tripapp.backend.users.Users;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.OffsetDateTime;

/**
 * Entity representing the many-to-many relationship between users and interests.
 * Links users to their selected interests.
 */
@Entity
@Table(name = "user_interest_assignments")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class UserInterestAssignment {
	@EmbeddedId
	private UserInterestAssignmentId id;

	@JsonBackReference
	@MapsId("userProviderId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	@JoinColumn(name = "user_provider_id", nullable = false)
	private Users user;

	@MapsId("interestId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	@JoinColumn(name = "interest_id", nullable = false)
	private Interest interest;

	@CreatedDate
	@Column(name = "created_at")
	private OffsetDateTime createdAt;

	/**
	 * Factory method to create a new user interest assignment.
	 *
	 * @param user the user entity
	 * @param interest the interest entity
	 * @return a new UserInterestAssignment instance
	 */
	public static UserInterestAssignment of(Users user, Interest interest) {
		UserInterestAssignmentId id = new UserInterestAssignmentId(user.getProviderId(), interest.getId());

		UserInterestAssignment assignment = new UserInterestAssignment();
		assignment.setId(id);
		assignment.setUser(user);
		assignment.setInterest(interest);
		assignment.setCreatedAt(OffsetDateTime.now());
		return assignment;
	}

}

