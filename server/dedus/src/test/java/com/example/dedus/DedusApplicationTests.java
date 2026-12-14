package com.example.dedus;

import com.example.dedus.user.User;
import com.example.dedus.user.UserRepository;
import com.example.dedus.user.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "orders.mail.initial-delay=1h")
class DedusApplicationTests {

    @Test
    @Transactional
    void bootstrapOnlyGrantsVerifiedUsersAndPreservesCatalog(@Autowired UserRepository users,
                                                            @Autowired JdbcTemplate jdbc) {
        var user = users.saveAndFlush(new User(UUID.randomUUID() + "@example.test", "unused"));
        var startup = new StartupData(users, jdbc, user.getEmail(), true);
        startup.run(null);
        assertFalse(user.getRole().contains(UserRole.SUPERUSER));
        user.markEmailVerified();
        int works = jdbc.queryForObject("select count(*) from repair_works", Integer.class);
        int parts = jdbc.queryForObject("select count(*) from components", Integer.class);
        assertTrue(works > 0 && parts > 0);
        startup.run(null);
        assertTrue(user.getRole().contains(UserRole.SUPERUSER));
        assertEquals(works, jdbc.queryForObject("select count(*) from repair_works", Integer.class));
        assertEquals(parts, jdbc.queryForObject("select count(*) from components", Integer.class));
    }

}
