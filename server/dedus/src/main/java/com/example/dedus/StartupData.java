package com.example.dedus;

import com.example.dedus.user.User;
import com.example.dedus.user.UserRepository;
import com.example.dedus.user.UserRole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class StartupData implements ApplicationRunner {
    private final UserRepository users;
    private final JdbcTemplate jdbc;
    private final String email;
    private final boolean seedCatalog;

    public StartupData(UserRepository users, JdbcTemplate jdbc, @Value("${SUPERUSER_EMAIL:}") String email,
                       @Value("${SEED_CATALOG:false}") boolean seedCatalog) {
        this.users = users;
        this.jdbc = jdbc;
        this.email = email.strip();
        this.seedCatalog = seedCatalog;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        jdbc.execute("create unique index if not exists users_email_normalized on users (lower(trim(email)))");
        if (!email.isBlank()) {
            users.findByEmailForUpdate(email).filter(User::isEmailVerified)
                    .ifPresent(user -> user.addRole(UserRole.SUPERUSER));
        }
        if (!seedCatalog) return;

        jdbc.update("""
                insert into repair_works (id, description, price)
                select nextval('repair_works_seq'), description, price from (values
                    ('Диагностика', 500), ('Замена экрана', 1500),
                    ('Замена аккумулятора', 900), ('Чистка', 800)
                ) as items(description, price)
                where not exists (select 1 from repair_works)
                """);
        jdbc.update("""
                insert into components (id, description, price)
                select nextval('components_seq'), description, price from (values
                    ('Дисплей', 4500), ('Аккумулятор', 2200), ('Шлейф', 600)
                ) as items(description, price)
                where not exists (select 1 from components)
                """);
    }
}
