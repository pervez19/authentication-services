package com.mycompany.authenticationservices.serviceImpl;


import com.mycompany.authenticationservices.dto.*;
import com.mycompany.authenticationservices.entity.UserEntity;
import com.mycompany.authenticationservices.entity.UserProfileEntity;
import com.mycompany.authenticationservices.exception.DuplicateException;
import com.mycompany.authenticationservices.mapper.*;
import com.mycompany.authenticationservices.repository.UserProfileRepository;
import com.mycompany.authenticationservices.repository.UserRepository;
import com.mycompany.authenticationservices.security.JwtTokenService;
import com.mycompany.authenticationservices.security.TokenRevocationService;
import com.mycompany.authenticationservices.service.AccountDetailsService;
import com.mycompany.authenticationservices.service.AuthenticationService;
import com.mycompany.authenticationservices.service.RoleService;
import com.mycompany.authenticationservices.service.UserService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class AuthenticationServiceImpl implements AuthenticationService {
    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;
    private final TokenRevocationService tokenRevocationService;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    private final UserRepository userRepository;

    private final RoleService roleService;
    private final AccountDetailsService accountDetailsService;
    private final UserProfileRepository userProfileRepository;


    @Override
    public LoginResponseDTO authenticateUser(LoginDTO loginDTO) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginDTO.email(),
                        loginDTO.password()
                )
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
        UserEntity user = (UserEntity) userService.loadUserByUsername(loginDTO.email());
        return issueTokens(user, authentication, System.currentTimeMillis());
    }

    @Override
    public LoginResponseDTO refreshToken(String refreshToken) {
        Claims claims = jwtTokenService.parseRefreshToken(refreshToken); // signature, expiry, token_type=refresh
        if (tokenRevocationService.isRevokedForUser(claims)) {
            throw new UnsupportedJwtException("Refresh token has been revoked");
        }
        String previousMark = tokenRevocationService.markUsed(claims);
        if (TokenRevocationService.USED.equals(previousMark)) {
            // Replay of an already-rotated refresh token: likely stolen. Kill every session of this user.
            tokenRevocationService.revokeAllTokensOf(claims.getSubject());
            throw new UnsupportedJwtException("Refresh token reuse detected; all sessions revoked");
        }
        if (previousMark != null) {
            throw new UnsupportedJwtException("Refresh token has been revoked");
        }
        // Re-load the user: deleted/disabled/locked users cannot refresh, and roles are up to date.
        UserEntity user = (UserEntity) userService.loadUserByUsername(claims.getSubject());
        return issueTokens(user, new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()),
                jwtTokenService.sessionStart(claims));
    }

    @Override
    public void logout(String accessToken, String refreshToken) {
        revokeIfValid(accessToken, jwtTokenService::parseAccessToken);
        revokeIfValid(refreshToken, jwtTokenService::parseRefreshToken);
    }

    private void revokeIfValid(String token, Function<String, Claims> parser) {
        if (StringUtils.isBlank(token)) {
            return;
        }
        Claims claims;
        try {
            claims = parser.apply(token);
        } catch (JwtException ex) {
            return; // expired or invalid: nothing left to revoke
        }
        tokenRevocationService.revokeToken(claims);
    }

    private LoginResponseDTO issueTokens(UserEntity user, Authentication authentication, long sessionStart) {
        return UserMapper.entityToLoginResponse().map(user)
                .setImageUrl(userProfileRepository.findByUser(user).map(UserProfileEntity::getImageUrl).orElse(null))
                .setToken(jwtTokenService.doGenerateToken(authentication))
                .setTokenDuration(jwtTokenService.getExpirationTime())
                .setRefreshToken(jwtTokenService.doGenerateRefreshToken(authentication, sessionStart))
                .setRefreshTokenDuration(jwtTokenService.getRefreshExpirationTime());
    }

    @Override
    @Transactional // account, user and profile: all saved or none
    public UserDTO registration(SignupDTO signupDTO){
        signupDTO.setPassword(passwordEncoder.encode(signupDTO.getPassword()));
        signupDTO.setEmail(StringUtils.trimToEmpty(signupDTO.getEmail()).toLowerCase(Locale.ROOT));
        if (userRepository.findByEmail(signupDTO.getEmail()).isPresent()) {
            throw new DuplicateException("Email Already exist !!");
        }

        // Signing up registers a new account; the registering user gets the shared Super Admin and Admin roles.
        // Roles (and an id) sent in the request are ignored: nobody can pick their own privileges.
        String accountId = accountDetailsService.save(new AccountDetailsDTO()).getAccountId();
        UserEntity userEntity = UserMapper.dtoToEntity().map(signupDTO)
                .setId(null) // always insert: an id from the request must never overwrite an existing user
                .setAccountId(accountId)
                .setPassword(signupDTO.getPassword())
                .setRoles(roleService.getDefaultRoles());
        UserEntity savedUser = userRepository.save(userEntity);
        userProfileRepository.createFor(savedUser);
        return UserMapper.entityToDto().map(savedUser);
    }
}
