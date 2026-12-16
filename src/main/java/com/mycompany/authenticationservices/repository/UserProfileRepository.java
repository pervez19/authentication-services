package com.mycompany.authenticationservices.repository;

import com.mycompany.authenticationservices.entity.UserEntity;
import com.mycompany.authenticationservices.entity.UserProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserProfileRepository extends JpaRepository<UserProfileEntity, Long> {

	Optional<UserProfileEntity> findByUser(UserEntity user);

	void deleteByUser(UserEntity user);

	/** Creates the empty profile every new user gets. */
	default UserProfileEntity createFor(UserEntity user) {
		UserProfileEntity profile = new UserProfileEntity();
		profile.setUser(user);
		profile.setIsDeleted(false);
		return save(profile);
	}
}
