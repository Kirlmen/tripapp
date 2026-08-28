package com.tripapp.backend.users.styles.traveler;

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

@Entity
@Table(name = "user_traveler_styles")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class UserTravelerStyles {
	@EmbeddedId
	private UserTravelerStylesId id;

	@JsonBackReference
	@MapsId("userProviderId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	@JoinColumn(name = "user_provider_id", nullable = false)
	private Users user;

	@MapsId("travelerStyleId")
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@OnDelete(action = OnDeleteAction.CASCADE)
	@JoinColumn(name = "traveler_style_id", nullable = false)
	private TravelerStyles travelerStyle;

	@CreatedDate
	@Column(name = "created_at")
	private OffsetDateTime createdAt;

	public static UserTravelerStyles of(Users users, TravelerStyles styles){
		UserTravelerStylesId id = new UserTravelerStylesId(users.getProviderId(), styles.getId());

		UserTravelerStyles e = new UserTravelerStyles();
		e.setId(id);
		e.setTravelerStyle(styles);
		e.setUser(users);
		e.setCreatedAt(OffsetDateTime.now());
		return e;
	}

}
