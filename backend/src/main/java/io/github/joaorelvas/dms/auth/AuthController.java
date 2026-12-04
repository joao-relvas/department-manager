package io.github.joaorelvas.dms.auth;

import java.time.Instant;

import org.springframework.web.bind.annotation.*;

import io.github.joaorelvas.dms.person.domain.Person;
import io.github.joaorelvas.dms.person.dto.PersonDto;
import io.github.joaorelvas.dms.person.service.PersonService;
import io.github.joaorelvas.dms.security.CurrentUser;
import io.github.joaorelvas.dms.security.TokenService;
import io.github.joaorelvas.dms.security.TokenService.IssuedToken;

@RestController
public class AuthController {
    private final AuthService authService;
    private final TokenService tokenService;
    private final PersonService personService;
    private final CurrentUser me;

    public AuthController(AuthService authService, TokenService tokenService, PersonService personService,
            CurrentUser me) {
        this.authService = authService;
        this.tokenService = tokenService;
        this.personService = personService;
        this.me = me;
    }

    public record LoginRequest(String username, String password) {}

    public record LoginResponse(String token, Instant expiresAt, PersonDto user) {}

    @PostMapping({ "/auth/login", "/login" })
    public LoginResponse login(@RequestBody LoginRequest req) {
        Person p = authService.authenticate(req.username(), req.password());
        IssuedToken t = tokenService.issue(p);
        return new LoginResponse(t.token(), t.expiresAt(), new PersonDto(p));
    }

    @GetMapping("/auth/me")
    public PersonDto currentUser() {
        return personService.getPerson(me.id());
    }

    @GetMapping("/health")
    public java.util.Map<String, String> health() {
        return java.util.Map.of("status", "UP");
    }
}
