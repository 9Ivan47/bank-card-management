package com.example.bankcards.service;

import com.example.bankcards.entity.User;
import com.example.bankcards.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private User createTestUser() {
        User user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setEmail("test@example.com");
        user.setPassword("plainpassword");
        user.setFirstName("Test");
        user.setLastName("User");
        return user;
    }

    @Test
    void save_ShouldEncodePassword_ForNewUser() {
        // Given
        User user = createTestUser();
        user.setId(null); // Новый пользователь

        when(passwordEncoder.encode("plainpassword")).thenReturn("encodedpassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        // When
        User result = userService.save(user);

        // Then
        verify(passwordEncoder).encode("plainpassword");
        verify(userRepository).save(user);
    }

    @Test
    void save_ShouldNotReencodePassword_WhenPasswordAlreadyEncoded() {
        // Given
        User existingUser = createTestUser();
        existingUser.setPassword("$2a$10$encodedpassword"); // Уже зашифрован

        User updatedUser = createTestUser();
        updatedUser.setPassword("$2a$10$encodedpassword"); // Тот же зашифрованный пароль

        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));
        // УБИРАЕМ ЛИШНИЙ СТАББИНГ: when(passwordEncoder.matches(any(), any())).thenReturn(true);
        when(userRepository.save(any(User.class))).thenReturn(updatedUser);

        // When
        User result = userService.save(updatedUser);

        // Then
        verify(passwordEncoder, never()).encode(any());
        verify(userRepository).save(updatedUser);
    }

    @Test
    void save_ShouldReencodePassword_WhenPasswordChanged() {
        // Given
        User existingUser = createTestUser();
        existingUser.setPassword("$2a$10$oldencoded"); // Старый зашифрованный пароль

        User updatedUser = createTestUser();
        updatedUser.setPassword("newpassword"); // Новый незашифрованный пароль

        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));
        when(passwordEncoder.matches("newpassword", "$2a$10$oldencoded")).thenReturn(false);
        when(passwordEncoder.encode("newpassword")).thenReturn("$2a$10$newencoded");
        when(userRepository.save(any(User.class))).thenReturn(updatedUser);

        // When
        User result = userService.save(updatedUser);

        // Then
        verify(passwordEncoder).encode("newpassword");
        verify(userRepository).save(updatedUser);
    }

    @Test
    void findByUsername_ShouldReturnUser() {
        // Given
        User user = createTestUser();

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));

        // When
        Optional<User> result = userService.findByUsername("testuser");

        // Then
        assertTrue(result.isPresent());
        assertEquals(1L, result.get().getId());
        verify(userRepository).findByUsername("testuser");
    }

    @Test
    void existsByUsername_ShouldCheckExistence() {
        // Given
        when(userRepository.existsByUsername("existinguser")).thenReturn(true);

        // When
        boolean exists = userService.existsByUsername("existinguser");

        // Then
        assertTrue(exists);
        verify(userRepository).existsByUsername("existinguser");
    }

    @Test
    void findById_ShouldReturnUser() {
        // Given
        User user = createTestUser();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        // When
        Optional<User> result = userService.findById(1L);

        // Then
        assertTrue(result.isPresent());
        assertEquals("testuser", result.get().getUsername());
        verify(userRepository).findById(1L);
    }
}