package com.mycompany.authenticationservices.service;

import java.util.List;


import com.mycompany.authenticationservices.dto.SignupDTO;
import com.mycompany.authenticationservices.dto.UserDTO;
import com.mycompany.authenticationservices.entity.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.userdetails.UserDetailsPasswordService;
import org.springframework.security.core.userdetails.UserDetailsService;

public interface UserService extends UserDetailsService, UserDetailsPasswordService {
	void deleteById(String accountId, Long id, UserEntity actor);
	Page<UserDTO> getUsers(String accountId, Pageable pageable);
	UserDTO getById(String accountId, Long id);
	UserDTO updateUser(UserDTO newUser, Long id, UserEntity actor);
	UserDTO patchUser(UserDTO newUser, Long id, UserEntity actor);
    List<UserDTO> getByAccountId(String accountId);


    UserDTO createUser(SignupDTO signupDTO, UserEntity actor);
}
