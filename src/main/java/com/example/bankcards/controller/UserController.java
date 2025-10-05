package com.example.bankcards.controller;

import com.example.bankcards.entity.User;
import com.example.bankcards.service.UserService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/admin/users")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {
    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

    @Autowired
    private UserService userService;

    // ADMIN: Получить всех пользователей с пагинацией
    @GetMapping
    public ResponseEntity<Page<User>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction) {

        logger.info("Admin fetching users - page: {}, size: {}, sort: {}, direction: {}",
                page, size, sort, direction);

        Sort.Direction sortDirection = direction.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sort));

        Page<User> users = userService.findAll(pageable);

        logger.debug("Found {} users out of {} total", users.getNumberOfElements(), users.getTotalElements());
        return ResponseEntity.ok(users);
    }

    // ADMIN: Поиск пользователей с фильтрацией
    @GetMapping("/search")
    public ResponseEntity<Page<User>> searchUsers(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String email,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction) {

        logger.info("Admin searching users - username: {}, email: {}, page: {}, size: {}",
                username, email, page, size);

        Sort.Direction sortDirection = direction.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sort));

        Page<User> users = userService.findByUsernameOrEmail(username, email, pageable);

        logger.debug("Found {} users matching search criteria", users.getNumberOfElements());
        return ResponseEntity.ok(users);
    }

    // ADMIN: Получить пользователя по ID
    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id) {
        logger.info("Admin fetching user by ID: {}", id);
        return userService.findById(id)
                .map(user -> {
                    logger.debug("User found: {} ({})", user.getUsername(), user.getEmail());
                    return ResponseEntity.ok(user);
                })
                .orElseGet(() -> {
                    logger.warn("User not found with ID: {}", id);
                    return ResponseEntity.notFound().build();
                });
    }

    // ADMIN: Создать пользователя
    @PostMapping
    public ResponseEntity<User> createUser(@Valid @RequestBody User user) {
        logger.info("Admin creating new user: {} ({})", user.getUsername(), user.getEmail());

        // Проверка уникальности username и email
        if (userService.existsByUsername(user.getUsername())) {
            logger.warn("Username already exists: {}", user.getUsername());
            throw new RuntimeException("Username is already taken");
        }
        if (userService.existsByEmail(user.getEmail())) {
            logger.warn("Email already exists: {}", user.getEmail());
            throw new RuntimeException("Email is already in use");
        }

        User savedUser = userService.save(user);
        logger.info("User created successfully: {} (ID: {})", savedUser.getUsername(), savedUser.getId());
        return ResponseEntity.ok(savedUser);
    }

    // ADMIN: Обновить пользователя
    @PutMapping("/{id}")
    public ResponseEntity<User> updateUser(@PathVariable Long id, @Valid @RequestBody User userDetails) {
        logger.info("Admin updating user ID: {}", id);

        User user = userService.findById(id)
                .orElseThrow(() -> {
                    logger.warn("User not found for update: {}", id);
                    return new RuntimeException("User not found");
                });

        // Проверка уникальности email (если изменился)
        if (!user.getEmail().equals(userDetails.getEmail()) &&
                userService.existsByEmail(userDetails.getEmail())) {
            logger.warn("Email already exists: {}", userDetails.getEmail());
            throw new RuntimeException("Email is already in use");
        }

        // Проверка уникальности username (если изменился)
        if (!user.getUsername().equals(userDetails.getUsername()) &&
                userService.existsByUsername(userDetails.getUsername())) {
            logger.warn("Username already exists: {}", userDetails.getUsername());
            throw new RuntimeException("Username is already taken");
        }

        user.setUsername(userDetails.getUsername());
        user.setEmail(userDetails.getEmail());
        user.setPassword(userDetails.getPassword()); // Добавляем обновление пароля
        user.setFirstName(userDetails.getFirstName());
        user.setLastName(userDetails.getLastName());
        user.setRoles(userDetails.getRoles());

        User updatedUser = userService.save(user);
        logger.info("User updated successfully: {} (ID: {})", updatedUser.getUsername(), updatedUser.getId());
        return ResponseEntity.ok(updatedUser);
    }

    // ADMIN: Удалить пользователя
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        logger.warn("Admin deleting user with ID: {}", id);
        if (userService.findById(id).isPresent()) {
            userService.deleteById(id);
            logger.info("User deleted successfully: {}", id);
            return ResponseEntity.ok().build();
        } else {
            logger.error("Attempt to delete non-existent user: {}", id);
            return ResponseEntity.notFound().build();
        }
    }
}