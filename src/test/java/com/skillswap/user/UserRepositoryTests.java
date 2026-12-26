package com.skillswap.user;

import com.skillswap.user.entity.User;
import com.skillswap.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class UserRepositoryTests {

    @Autowired
    private UserRepository users;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesAndReloadsUserByEmail() {
        String email = UUID.randomUUID() + "@example.com";
        User saved = users.saveAndFlush(new User(" Asha ", " " + email + " ", "test-hash"));
        entityManager.clear();

        User found = users.findByEmailIgnoreCase(email.toUpperCase(java.util.Locale.ROOT)).orElseThrow();
        assertNotNull(saved.getId());
        assertEquals(saved.getId(), found.getId());
        assertEquals("Asha", found.getDisplayName());
        assertEquals(email, found.getEmail());
    }

    @Test
    void rejectsDuplicateEmailRegardlessOfCase() {
        String email = UUID.randomUUID() + "@example.com";
        users.saveAndFlush(new User("Asha", email, "test-hash"));
        User duplicate = new User("Sam", email.toUpperCase(java.util.Locale.ROOT), "test-hash");
        assertThrows(DataIntegrityViolationException.class, () -> users.saveAndFlush(duplicate));
    }
}
