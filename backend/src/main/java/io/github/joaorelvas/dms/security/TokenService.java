package io.github.joaorelvas.dms.security;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import io.github.joaorelvas.dms.person.domain.Person;

@Service
public class TokenService {
	private final JwtEncoder encoder;
	private final SecurityProperties props;

	public TokenService(JwtEncoder encoder, SecurityProperties props) {
		this.encoder = encoder;
		this.props = props;
	}

	public record IssuedToken(String token, Instant expiresAt) {}

	public IssuedToken issue(Person person) {
		Instant now = Instant.now();
		Instant exp = now.plus(props.jwtTtlMinutes(), ChronoUnit.MINUTES);
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer("dms")
				.issuedAt(now)
				.expiresAt(exp)
				.subject(String.valueOf(person.getId()))
				.claim(SecurityConfig.ROLE_CLAIM, person.getType().name())
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new IssuedToken(token, exp);
	}
}
