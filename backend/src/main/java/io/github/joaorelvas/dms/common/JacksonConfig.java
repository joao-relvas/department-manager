package io.github.joaorelvas.dms.common;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

/**
 * Convenção de datas: todos os LocalDateTime representam hora UTC (a JVM corre
 * em UTC — ver DmsApplication). São enviados como ISO-8601 com sufixo "Z",
 * para que o browser os converta corretamente para a hora local do utilizador.
 */
@Configuration
public class JacksonConfig {
	private static final DateTimeFormatter OUT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");

	@Bean
	Jackson2ObjectMapperBuilderCustomizer utcDates() {
		return builder -> builder
				.serializerByType(LocalDateTime.class, new JsonSerializer<LocalDateTime>() {
					@Override
					public void serialize(LocalDateTime v, JsonGenerator g, SerializerProvider p) throws IOException {
						g.writeString(OUT.format(v));
					}
				})
				.deserializerByType(LocalDateTime.class, new JsonDeserializer<LocalDateTime>() {
					@Override
					public LocalDateTime deserialize(JsonParser p, DeserializationContext ctx) throws IOException {
						String s = p.getValueAsString();
						if (s == null || s.isBlank()) return null;
						try {
							return OffsetDateTime.parse(s).withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
						} catch (DateTimeParseException e) {
							return LocalDateTime.parse(s); // sem fuso: assume UTC
						}
					}
				});
	}
}
