package com.mycompany.authenticationservices.entity;

import java.io.Serializable;

import com.mycompany.authenticationservices.enums.Gender;
import com.mycompany.authenticationservices.enums.Religion;
import jakarta.persistence.*;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import lombok.Data;


@Data
@Entity(name = "user_profile")
@EntityListeners(AuditingEntityListener.class)
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
public class UserProfileEntity extends AuditModel<Long> implements Serializable {

	private static final long serialVersionUID = -2723166795835115030L;

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	private Long id;

	// Each user has exactly one profile. No cascade: the profile must never create or change the user.
	@OneToOne(optional = false)
	@JoinColumn(name = "user_id", nullable = false, unique = true)
	private UserEntity user;

	@Column(name = "image_url")
	private String imageUrl;

	// Epoch milliseconds. (@Past was removed: it does not support Long and failed every save.)
	@Column(name = "birth_date")
	private Long birthDate;
	@Enumerated(EnumType.STRING)
	private Gender gender;

	@Enumerated(EnumType.STRING)
	private Religion religion;

	@Column(name = "is_deleted")
	private Boolean isDeleted;
}
