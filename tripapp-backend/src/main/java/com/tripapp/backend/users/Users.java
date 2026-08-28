package com.tripapp.backend.users;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.tripapp.backend.profile.VisitedCountry;
import com.tripapp.backend.social.friendship.Friendship;
import com.tripapp.backend.trips.Trips;
import com.tripapp.backend.users.interests.UserInterestAssignment;
import com.tripapp.backend.users.styles.traveler.UserTravelerStyles;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.proxy.HibernateProxy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@AllArgsConstructor
@Getter
@Setter
@NoArgsConstructor
@Table(name = "users")
@EntityListeners(AuditingEntityListener.class)
public class Users {

	/**
	 * providerId unique id of the user, given by the third party provider that user registered.
	 * This is now the primary key - OAuth sub claim (Google: 21 digits, Apple: dot-separated string)
	 */
	@Id
	@EqualsAndHashCode.Include
	@Size(max = 255)
	@NotNull
	@Column(name = "provider_id", nullable = false)
	private String providerId;

	@Size(max = 255)
	@NotNull
	@Column(name = "email", nullable = false)
	private String email;

	@Size(max = 50)
	@NotNull
	@Column(name = "name", nullable = false, length = 50)
	private String name;

	@Size(max = 50)
	@Column(name = "username", length = 30)
	private String username;

	@Size(max = 2)
	@Column(name = "country")
	private String country;

	@Size(max = 10)
	@Column(name = "gender", length = 10)
	private String gender;

	@Column(name = "date_of_birth")
	private LocalDate dateOfBirth;

	@NotNull
	@Column(name = "created_at", nullable = false, updatable = false)
	@CreatedDate
	private OffsetDateTime createdAt;

	@LastModifiedDate
	@Column(name = "updated_at", updatable = true, insertable = false)
	private OffsetDateTime updatedAt;

	@Column(name = "last_login")
	private OffsetDateTime lastLogin;

	@Size(max = 255)
	@NotNull
	@Column(name = "provider", nullable = false)
	private String provider;

	@NotNull
	@Column(name = "user_role_id", nullable = false)
	@ColumnDefault("10")
	private Integer userRoleId = RoleConstants.ONBOARDING_ID;

	@Size(max = 512)
	@Column(name = "avatar_url", length = 512)
	private String avatarUrl;

	@OneToMany(mappedBy = "user")
	@JsonManagedReference
	private Set<UserTravelerStyles> userTravelerStyles = new LinkedHashSet<>();

	@JsonManagedReference
	@OneToMany(mappedBy = "userProviderId")
	private Set<UserKnownLanguages> userKnownLanguages = new LinkedHashSet<>();

	@JsonManagedReference
	@OneToMany(mappedBy = "user")
	private Set<UserInterestAssignment> userInterestAssignments = new LinkedHashSet<>();

	@JsonManagedReference
	@OneToMany(mappedBy = "providerId")
	private Set<Trips> trips = new LinkedHashSet<>();

	@JsonManagedReference
	@OneToMany(mappedBy = "providerId")
	private Set<VisitedCountry> visitedCountries = new LinkedHashSet<>();

	@Size(max = 30)
	@Column(name = "instagram_username", length = 30)
	private String instagramUsername;

	@Size(max = 24)
	@Column(name = "tiktok_username", length = 24)
	private String tiktokUsername;

	@Size(max = 160)
	@Column(name = "about_me", length = 160)
	private String aboutMe;

	@OneToMany(mappedBy = "sentUser")
	private Set<Friendship> friendships = new LinkedHashSet<>();

	@PrePersist
	public void applyDefaultRole(){
		if(userRoleId == null){
			this.userRoleId = RoleConstants.ONBOARDING_ID;
		}
	}

	@Override
	public final boolean equals(Object o) {
		if (this == o) return true;
		if (o == null) return false;
		Class<?> oEffectiveClass = o instanceof HibernateProxy ? ((HibernateProxy) o).getHibernateLazyInitializer().getPersistentClass() : o.getClass();
		Class<?> thisEffectiveClass = this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass() : this.getClass();
		if (thisEffectiveClass != oEffectiveClass) return false;
		Users users = (Users) o;
		return getProviderId() != null && Objects.equals(getProviderId(), users.getProviderId());
	}

	@Override
	public final int hashCode() {
		return this instanceof HibernateProxy ? ((HibernateProxy) this).getHibernateLazyInitializer().getPersistentClass().hashCode() : getClass().hashCode();
	}
}
