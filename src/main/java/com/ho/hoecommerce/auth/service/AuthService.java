package com.ho.hoecommerce.auth.service;

import com.ho.hoecommerce.auth.api.dto.LoginRequest;
import com.ho.hoecommerce.auth.api.dto.LoginResponse;
import com.ho.hoecommerce.auth.api.dto.MeResponse;
import com.ho.hoecommerce.auth.api.dto.RegisterRequest;
import com.ho.hoecommerce.auth.api.dto.RegisterResponse;
import com.ho.hoecommerce.auth.entity.RoleEntity;
import com.ho.hoecommerce.auth.entity.UserEntity;
import com.ho.hoecommerce.auth.model.RoleCodes;
import com.ho.hoecommerce.auth.model.UserStatus;
import com.ho.hoecommerce.auth.repo.RoleRepository;
import com.ho.hoecommerce.auth.repo.UserRepository;
import com.ho.hoecommerce.common.api.ErrorCode;
import com.ho.hoecommerce.common.exception.ConflictException;
import com.ho.hoecommerce.common.exception.UnauthorizedException;
import com.ho.hoecommerce.config.JwtProperties;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            JwtEncoder jwtEncoder,
            JwtProperties jwtProperties
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.jwtProperties = jwtProperties;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ConflictException(ErrorCode.BIZ_IDEMPOTENCY_CONFLICT, "email already exists");
        }

        RoleEntity userRole = ensureRole(RoleCodes.ROLE_USER);

        UserEntity user = new UserEntity();
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setStatus(UserStatus.ACTIVE);
        user.setNickname(request.nickname());
        user.getRoles().add(userRole);

        UserEntity saved = userRepository.save(user);
        return new RegisterResponse(saved.getId(), saved.getEmail(), saved.getNickname());
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        UserEntity user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new UnauthorizedException("invalid credentials"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UnauthorizedException("user disabled");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("invalid credentials");
        }

        List<String> roles = user.getRoles().stream()
                .map(RoleEntity::getCode)
                .distinct()
                .toList();

        String token = issueToken(user, roles);
        return new LoginResponse(token, jwtProperties.ttlSeconds(), roles);
    }

    public MeResponse me(Jwt jwt) {
        long id = Long.parseLong(jwt.getSubject());
        String email = jwt.getClaimAsString("email");
        List<String> roles = jwt.getClaimAsStringList("roles");
        return new MeResponse(id, email, roles);
    }

    private String issueToken(UserEntity user, List<String> roles) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(jwtProperties.ttlSeconds());

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.issuer())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(String.valueOf(user.getId()))
                .claim("email", user.getEmail())
                .claim("roles", roles)
                .claim("jti", UUID.randomUUID().toString())
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private RoleEntity ensureRole(String code) {
        return roleRepository.findByCode(code).orElseGet(() -> {
            try {
                RoleEntity role = new RoleEntity();
                role.setCode(code);
                return roleRepository.save(role);
            } catch (DataIntegrityViolationException ex) {
                return roleRepository.findByCode(code).orElseThrow(() -> ex);
            }
        });
    }
}
