package io.github.joaorelvas.dms.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.joaorelvas.dms.exceptions.AppException;
import io.github.joaorelvas.dms.exceptions.ErrorMessage;
import io.github.joaorelvas.dms.person.domain.Person;
import io.github.joaorelvas.dms.person.repository.PersonRepository;
import io.github.joaorelvas.dms.security.LoginAttemptService;

@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final PersonRepository personRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService attempts;
    /** Hash fictício para que um identificador inexistente demore o mesmo que uma password errada. */
    private final String dummyHash;

    public AuthService(PersonRepository personRepository, PasswordEncoder passwordEncoder,
            LoginAttemptService attempts) {
        this.personRepository = personRepository;
        this.passwordEncoder = passwordEncoder;
        this.attempts = attempts;
        this.dummyHash = passwordEncoder.encode("dummy-password-for-timing");
    }

    @Transactional(readOnly = true)
    public Person authenticate(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new AppException(ErrorMessage.INVALID_CREDENTIALS);
        }
        if (attempts.isLocked(username)) {
            throw new AppException(ErrorMessage.TOO_MANY_ATTEMPTS, attempts.lockoutMinutes());
        }
        Person person = personRepository.findByUsernameIgnoreCase(username.trim()).orElse(null);
        boolean ok = passwordEncoder.matches(password, person != null ? person.getPassword() : dummyHash);
        if (person == null || !ok) {
            attempts.onFailure(username);
            log.info("Login falhado para '{}'", username.trim());
            throw new AppException(ErrorMessage.INVALID_CREDENTIALS);
        }
        attempts.onSuccess(username);
        return person;
    }
}
