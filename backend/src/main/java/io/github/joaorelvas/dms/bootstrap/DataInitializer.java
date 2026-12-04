package io.github.joaorelvas.dms.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import io.github.joaorelvas.dms.person.domain.Person;
import io.github.joaorelvas.dms.person.domain.Person.PersonType;
import io.github.joaorelvas.dms.person.repository.PersonRepository;

/**
 * No arranque:
 *  1. Converte passwords antigas guardadas em texto simples para BCrypt.
 *  2. Garante que existe uma conta de administrador (app.admin.*).
 */
@Component
public class DataInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final PersonRepository personRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminPassword;

    public DataInitializer(PersonRepository personRepository, PasswordEncoder passwordEncoder,
            @Value("${app.admin.username}") String adminUsername, @Value("${app.admin.password}") String adminPassword) {
        this.personRepository = personRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int migrated = 0;
        for (Person p : personRepository.findAll()) {
            String pw = p.getPassword();
            if (pw == null || !pw.startsWith("$2")) {
                p.setPassword(passwordEncoder.encode(pw == null ? "" : pw));
                migrated++;
            }
        }
        if (migrated > 0) log.warn("{} password(s) em texto simples convertida(s) para BCrypt.", migrated);

        if (personRepository.findByUsernameIgnoreCase(adminUsername).isEmpty()) {
            personRepository.save(new Person("Administrador", adminUsername, PersonType.ADMINISTRATOR, null, null,
                passwordEncoder.encode(adminPassword)));
            log.info("Conta de administrador '{}' criada.", adminUsername);
            if ("admin".equals(adminPassword)) {
                log.warn("A conta de administrador usa a password por omissão. Defina ADMIN_PASSWORD em produção.");
            }
        }
    }
}
