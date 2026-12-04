package io.github.joaorelvas.dms;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DmsApplication {

	public static void main(String[] args) {
		// Todas as datas são guardadas em UTC; o frontend converte para hora local.
		TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
		SpringApplication.run(DmsApplication.class, args);
	}

}
