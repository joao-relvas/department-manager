package io.github.joaorelvas.dms.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

/**
 * Proteção simples contra força bruta: após N falhas para o mesmo identificador,
 * bloqueia novas tentativas durante alguns minutos. Em memória (por instância).
 */
@Service
public class LoginAttemptService {
	private record Attempts(int count, Instant lockedUntil) {}

	private final ConcurrentHashMap<String, Attempts> attempts = new ConcurrentHashMap<>();
	private final int maxAttempts;
	private final Duration lockout;

	public LoginAttemptService(SecurityProperties props) {
		this.maxAttempts = props.maxLoginAttempts();
		this.lockout = Duration.ofMinutes(props.lockoutMinutes());
	}

	private static String key(String username) {
		return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
	}

	public boolean isLocked(String username) {
		Attempts a = attempts.get(key(username));
		if (a == null || a.lockedUntil() == null) return false;
		if (Instant.now().isAfter(a.lockedUntil())) {
			attempts.remove(key(username));
			return false;
		}
		return true;
	}

	public long lockoutMinutes() {
		return lockout.toMinutes();
	}

	public void onFailure(String username) {
		attempts.compute(key(username), (k, a) -> {
			int count = (a == null ? 0 : a.count()) + 1;
			Instant until = count >= maxAttempts ? Instant.now().plus(lockout) : null;
			return new Attempts(count, until);
		});
	}

	public void onSuccess(String username) {
		attempts.remove(key(username));
	}
}
