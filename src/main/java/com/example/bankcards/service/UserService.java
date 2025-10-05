package com.example.bankcards.service;

import com.example.bankcards.entity.User;
import com.example.bankcards.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {
    private static final Logger logger = LoggerFactory.getLogger(UserService.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Метод для пагинации
    public Page<User> findAll(Pageable pageable) {
        logger.debug("Fetching users with pagination - page: {}, size: {}",
                pageable.getPageNumber(), pageable.getPageSize());
        return userRepository.findAll(pageable);
    }

    public Page<User> findByUsernameOrEmail(String username, String email, Pageable pageable) {
        if (username != null && email != null) {
            logger.debug("Searching users by username: '{}' and email: '{}'", username, email);
            return userRepository.findByUsernameContainingIgnoreCaseAndEmailContainingIgnoreCase(username, email, pageable);
        } else if (username != null) {
            logger.debug("Searching users by username: '{}'", username);
            return userRepository.findByUsernameContainingIgnoreCase(username, pageable);
        } else if (email != null) {
            logger.debug("Searching users by email: '{}'", email);
            return userRepository.findByEmailContainingIgnoreCase(email, pageable);
        } else {
            logger.debug("No search criteria provided, returning all users");
            return userRepository.findAll(pageable);
        }
    }

    // Существующие методы оставляем как есть
    public List<User> findAll() {
        logger.info("Fetching all users from database");
        return userRepository.findAll();
    }

    public Optional<User> findById(Long id) {
        logger.debug("Searching user by ID: {}", id);
        return userRepository.findById(id);
    }

    public Optional<User> findByUsername(String username) {
        logger.debug("Searching user by username: {}", username);
        return userRepository.findByUsername(username);
    }

    public User save(User user) {
        if (user.getId() == null) {
            logger.info("Creating new user: {} ({})", user.getUsername(), user.getEmail());
            // Всегда шифруем пароль при создании
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        } else {
            logger.info("Updating user ID: {} - {}", user.getId(), user.getUsername());

            // Получаем существующего пользователя из базы
            User existingUser = userRepository.findById(user.getId())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Проверяем, является ли переданный пароль уже зашифрованным
            boolean isPasswordEncrypted = user.getPassword().startsWith("$2a$");

            if (isPasswordEncrypted) {
                // Если пароль уже зашифрован - значит он не менялся, оставляем как есть
                logger.debug("Password already encrypted for user {}, no changes needed", user.getUsername());
            } else {
                // Если пароль не зашифрован - проверяем, действительно ли он изменился
                boolean isPasswordActuallyChanged = !passwordEncoder.matches(user.getPassword(), existingUser.getPassword());

                if (isPasswordActuallyChanged) {
                    // Пароль действительно изменился - шифруем новый
                    logger.debug("Password actually changed for user {}, encrypting new password", user.getUsername());
                    user.setPassword(passwordEncoder.encode(user.getPassword()));
                } else {
                    // Пароль не изменился - оставляем старый зашифрованный
                    logger.debug("Password not actually changed for user {}, keeping existing encrypted password", user.getUsername());
                    user.setPassword(existingUser.getPassword());
                }
            }
        }
        return userRepository.save(user);
    }

    public void deleteById(Long id) {
        logger.warn("Deleting user with ID: {}", id);
        userRepository.deleteById(id);
    }

    public boolean existsByUsername(String username) {
        logger.debug("Checking if username exists: {}", username);
        return userRepository.existsByUsername(username);
    }

    public boolean existsByEmail(String email) {
        logger.debug("Checking if email exists: {}", email);
        return userRepository.existsByEmail(email);
    }
}