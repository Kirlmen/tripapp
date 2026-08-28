package com.tripapp.backend.users;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@AllArgsConstructor
@Getter
@Setter
@NoArgsConstructor
@Table(name = "authorities")
public class Authority {
	@Id
	@Column(name = "id", nullable = false)
	private Integer id;

	@Size(max = 50)
	@NotNull
	@Column(name = "role_name", nullable = false, length = 50)
	private String roleName;

	@Override
	public String toString() {
		return "Authority{" +
				"id=" + id +
				", roleName='" + roleName +
				'}';
	}
}
