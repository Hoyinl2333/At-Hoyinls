package com.ho.hoecommerce.auth.seed;

import com.ho.hoecommerce.auth.entity.RoleEntity;
import com.ho.hoecommerce.auth.entity.UserEntity;
import com.ho.hoecommerce.auth.model.RoleCodes;
import com.ho.hoecommerce.auth.model.UserStatus;
import com.ho.hoecommerce.auth.repo.RoleRepository;
import com.ho.hoecommerce.auth.repo.UserRepository;
import com.ho.hoecommerce.config.SeedProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo")
public class DemoSeedRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoSeedRunner.class);

    private final SeedProperties seedProperties;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoSeedRunner(
            SeedProperties seedProperties,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.seedProperties = seedProperties;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!seedProperties.enabled()) {
            return;
        }

        RoleEntity roleUser = ensureRole(RoleCodes.ROLE_USER);
        RoleEntity roleAdmin = ensureRole(RoleCodes.ROLE_ADMIN);
        RoleEntity roleStaffCatalog = ensureRole(RoleCodes.ROLE_STAFF_CATALOG);
        RoleEntity roleStaffOrder = ensureRole(RoleCodes.ROLE_STAFF_ORDER);
        RoleEntity roleStaffMarketing = ensureRole(RoleCodes.ROLE_STAFF_MARKETING);
        RoleEntity roleAnalyst = ensureRole(RoleCodes.ROLE_ANALYST);

        userRepository.findByEmail(seedProperties.adminEmail()).ifPresentOrElse(
                existing -> log.info("seed admin exists: {}", existing.getEmail()),
                () -> {
                    UserEntity admin = new UserEntity();
                    admin.setEmail(seedProperties.adminEmail());
                    admin.setPasswordHash(passwordEncoder.encode(seedProperties.adminPassword()));
                    admin.setStatus(UserStatus.ACTIVE);
                    admin.setNickname("admin");
                    admin.getRoles().add(roleUser);
                    admin.getRoles().add(roleAdmin);
                    userRepository.save(admin);
                    log.info("seed admin created: {}", admin.getEmail());
                }
        );

        seedStaffUser("catalog@hoe.com", "catalog", roleUser, roleStaffCatalog);
        seedStaffUser("order@hoe.com", "order", roleUser, roleStaffOrder);
        seedStaffUser("analyst@hoe.com", "analyst", roleUser, roleAnalyst);
        seedStaffUser("marketing@hoe.com", "marketing", roleUser, roleStaffMarketing);
    }

    private void seedStaffUser(String email, String nickname, RoleEntity... roles) {
        userRepository.findByEmail(email).ifPresentOrElse(
                existing -> log.info("seed staff exists: {}", existing.getEmail()),
                () -> {
                    UserEntity user = new UserEntity();
                    user.setEmail(email);
                    user.setPasswordHash(passwordEncoder.encode(seedProperties.adminPassword()));
                    user.setStatus(UserStatus.ACTIVE);
                    user.setNickname(nickname);
                    for (RoleEntity role : roles) {
                        user.getRoles().add(role);
                    }
                    userRepository.save(user);
                    log.info("seed staff created: {}", user.getEmail());
                }
        );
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
