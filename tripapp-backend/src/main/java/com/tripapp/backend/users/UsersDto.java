package com.tripapp.backend.users;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonAutoDetect(creatorVisibility = JsonAutoDetect.Visibility.NONE,
		fieldVisibility = JsonAutoDetect.Visibility.NONE,
		getterVisibility = JsonAutoDetect.Visibility.NONE,
		isGetterVisibility = JsonAutoDetect.Visibility.NONE,
		setterVisibility = JsonAutoDetect.Visibility.NONE)
public class UsersDto {

	private String provider;
	private String providerId;
	private String email;
	private String name;
	private String username;
	private String country;
	private String gender;
	private LocalDate dateOfBirth;
	private Authority authority;

	public UsersDto(String email, String name, String provider, String providerId) {
		this.email = email;
		this.name = name;
		this.provider = provider;
		this.providerId = providerId;
	}
	public UsersDto(String email, String name, String provider) {
		this.email = email;
		this.name = name;
		this.provider = provider;
	}

	@Override
	public String toString() {
		return "UsersDto{" +
				"provider='" + provider + '\'' +
				", providerId='" + providerId + '\'' +
				", email='" + email + '\'' +
				", name='" + name + '\'' +
				", username='" + username + '\'' +
				", country='" + country + '\'' +
				", gender='" + gender + '\'' +
				", dateOfBirth=" + dateOfBirth +
				((authority != null) ? ", authority=" + authority : "") +
				'}';
	}

}
