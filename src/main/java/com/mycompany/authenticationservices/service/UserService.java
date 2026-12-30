package com.mycompany.authenticationservices.service;

import com.mycompany.authenticationservices.dto.SignupDTO;
import com.mycompany.authenticationservices.dto.UserDTO;
import com.mycompany.authenticationservices.filter.SearchFilter;
import com.mycompany.authenticationservices.security.AuthenticatedUser;
import org.springframework.security.core.userdetails.UserDetailsPasswordService;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.Set;

public interface UserService extends UserDetailsService, UserDetailsPasswordService {
	void deleteById(Long id, AuthenticatedUser actor);
	/** A PagedResult, or the whole List when isPagedResult=false. */
	Object findAll(String accountId, SearchFilter filter);
	UserDTO getById(String accountId, Long id);
	UserDTO updateUser(UserDTO newUser, Long id, AuthenticatedUser actor);
	UserDTO patchUser(UserDTO newUser, Long id, AuthenticatedUser actor);
	/** Makes these the user's only roles; a user who loses one is signed out everywhere. */
	UserDTO setRoles(Long id, Set<Long> roleIds, AuthenticatedUser actor);


    UserDTO createUser(SignupDTO signupDTO, AuthenticatedUser actor);
}
