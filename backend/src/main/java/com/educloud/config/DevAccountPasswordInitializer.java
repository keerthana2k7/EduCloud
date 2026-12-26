package com.educloud.config;

import com.educloud.entity.User;
import com.educloud.entity.enums.RoleName;
import com.educloud.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Unlocks seeded development accounts strictly in the {@code dev} profile using
 * locally supplied environment variables — eliminating publicly known static
 * password hashes from {@code V99__seed_dev_data.sql}.
 *
 * <p>Never logs passwords or hashes. Accounts stay locked ({@code active=false})
 * whenever their corresponding environment variable is unset.
 */
@Component
@Profile("dev")
public class DevAccountPasswordInitializer implements ApplicationRunner {

    public static final String LOCKED_SENTINEL = "LOCKED_SET_VIA_DEV_ENV_BOOTSTRAP";
    private static final Logger log = LoggerFactory.getLogger(DevAccountPasswordInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminPassword;
    private final String facultyPassword;
    private final String studentPassword;

    public DevAccountPasswordInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${DEV_ADMIN_PASSWORD:}") String adminPassword,
            @Value("${DEV_FACULTY_PASSWORD:}") String facultyPassword,
            @Value("${DEV_STUDENT_PASSWORD:}") String studentPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
        this.facultyPassword = facultyPassword;
        this.studentPassword = studentPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<User> allUsers = userRepository.findAll();
        int adminUnlocked = unlockByRole(allUsers, RoleName.ROLE_ADMIN, adminPassword, "DEV_ADMIN_PASSWORD");
        int facultyUnlocked = unlockByRole(allUsers, RoleName.ROLE_FACULTY, facultyPassword, "DEV_FACULTY_PASSWORD");
        int studentUnlocked = unlockByRole(allUsers, RoleName.ROLE_STUDENT, studentPassword, "DEV_STUDENT_PASSWORD");

        if (adminUnlocked + facultyUnlocked + studentUnlocked > 0) {
            log.info("Dev account bootstrap unlocked: admin={}, faculty={}, student={}",
                    adminUnlocked, facultyUnlocked, studentUnlocked);
        }
    }

    private int unlockByRole(List<User> users, RoleName role, String rawPassword, String envName) {
        List<User> locked = users.stream()
                .filter(u -> LOCKED_SENTINEL.equals(u.getPasswordHash()))
                .filter(u -> u.getRoles().stream().anyMatch(r -> r.getName() == role))
                .toList();

        if (locked.isEmpty()) {
            return 0;
        }
        if (rawPassword == null || rawPassword.isBlank()) {
            log.warn("{} is not set; {} seeded {} account(s) remain locked.", envName, locked.size(), role);
            return 0;
        }
        if (rawPassword.length() < 8) {
            log.warn("{} must be at least 8 characters; {} seeded {} account(s) remain locked.", envName, locked.size(), role);
            return 0;
        }

        String encoded = passwordEncoder.encode(rawPassword);
        int unlocked = 0;
        for (User user : locked) {
            // Keep intentionally inactive fixture account permanently locked without a valid hash.
            if ("student50@educloud.dev".equalsIgnoreCase(user.getEmail())) {
                continue;
            }
            user.setPasswordHash(encoded);
            user.setActive(true);
            userRepository.save(user);
            unlocked++;
        }
        return unlocked;
    }
}
