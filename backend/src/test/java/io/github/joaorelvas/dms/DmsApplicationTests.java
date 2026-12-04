package io.github.joaorelvas.dms;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Fluxo completo com autenticação real (JWT) sobre H2. */
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DmsApplicationTests {
	@Autowired MockMvc mvc;
	@Autowired ObjectMapper json;

	static String admin, regente, assistant, student, other;
	static long regenteId, assistantId, studentId, otherId, ucId, evalTestId, evalProjId, submissionId;

	private String login(String username, String pw) throws Exception {
		String body = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(Map.of("username", username, "password", pw))))
			.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		return "Bearer " + json.readTree(body).get("token").asText();
	}

	private JsonNode call(MockHttpServletRequestBuilder req, String token, Object body, int expected) throws Exception {
		if (token != null) req.header("Authorization", token);
		if (body != null) req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
		String res = mvc.perform(req).andExpect(status().is(expected)).andReturn().getResponse().getContentAsString();
		return res.isEmpty() ? null : json.readTree(res);
	}

	private long createPerson(String name, String username, String type) throws Exception {
		return call(post("/people"), admin, Map.of("name", name, "username", username, "type", type,
			"email", username + "@example.com", "password", "password123"), 200).get("id").asLong();
	}

	@Test @Order(1)
	void unauthenticatedRequestsAreRejected() throws Exception {
		mvc.perform(get("/people")).andExpect(status().isUnauthorized());
		mvc.perform(get("/ucs")).andExpect(status().isUnauthorized());
		mvc.perform(get("/health")).andExpect(status().isOk());
		mvc.perform(get("/people").header("Authorization", "Bearer forged.token.value"))
			.andExpect(status().isUnauthorized());
	}

	@Test @Order(2)
	void loginAndSetup() throws Exception {
		call(post("/auth/login"), null, Map.of("username", "admin", "password", "wrong"), 401);
		admin = login("admin", "admin-test-pass");

		regenteId = createPerson("Ana Regente", "u100", "MAIN_TEACHER");
		assistantId = createPerson("Bruno Assistente", "u101", "TEACHING_ASSISTANT");
		studentId = createPerson("Carla Aluna", "u200", "STUDENT");
		otherId = createPerson("Duarte Aluno", "u201", "STUDENT");
		call(post("/people"), admin, Map.of("name", "X", "username", "u200", "type", "STUDENT",
			"password", "password123"), 409);
		call(post("/people"), admin, Map.of("name", "X", "username", "u999", "type", "STUDENT",
			"password", "short"), 400);

		regente = login("u100", "password123");
		assistant = login("u101", "password123");
		student = login("u200", "password123");
		other = login("u201", "password123");

		// Passwords nunca saem da API
		JsonNode people = call(get("/people"), admin, null, 200);
		for (JsonNode p : people) org.junit.jupiter.api.Assertions.assertFalse(p.has("password"));

		ucId = call(post("/ucs"), admin, Map.of("code", "ES", "name", "Engenharia de Software",
			"semester", 1, "ects", 6), 200).get("id").asLong();
		call(put("/ucs/" + ucId + "/regente"), admin, Map.of("regenteId", regenteId), 200);
		call(put("/ucs/" + ucId + "/assistant"), regente, Map.of("assistantId", assistantId), 200);
		call(post("/ucs/" + ucId + "/students"), regente, List.of(studentId, otherId), 200);
	}

	@Test @Order(3)
	void roleChecks() throws Exception {
		call(get("/people"), student, null, 403);
		call(post("/ucs"), regente, Map.of("code", "X", "name", "Y", "semester", 1, "ects", 6), 403);
		call(post("/ucs/" + ucId + "/students"), assistant, List.of(studentId), 403);
		call(get("/people/" + otherId), student, null, 403);
		call(get("/people/" + studentId), regente, null, 200); // docente do aluno
		mvc.perform(get("/auth/me").header("Authorization", student))
			.andExpect(status().isOk()).andExpect(jsonPath("$.username").value("u200"))
			.andExpect(jsonPath("$.password").doesNotExist());
	}

	@Test @Order(4)
	void evaluations() throws Exception {
		LocalDateTime d = LocalDateTime.now().plusDays(7).withNano(0);
		evalTestId = call(post("/ucs/" + ucId + "/evaluations"), regente, Map.of("title", "Teste 1", "type", "TESTE",
			"dateTime", d.toString(), "weight", 50), 200).get("id").asLong();
		evalProjId = call(post("/ucs/" + ucId + "/evaluations"), regente, Map.of("title", "Projeto", "type", "PROJETO",
			"dateTime", d.plusDays(3).toString(), "weight", 50), 200).get("id").asLong();
		// Soma de pesos > 100%
		call(post("/ucs/" + ucId + "/evaluations"), regente, Map.of("title", "Extra", "type", "TESTE",
			"dateTime", d.plusDays(10).toString(), "weight", 10), 400);
		// Mesmo dia
		call(post("/ucs/" + ucId + "/evaluations"), regente, Map.of("title", "Extra", "type", "TESTE",
			"dateTime", d.toString(), "weight", 1), 400);
		// Assistente não cria avaliações
		call(post("/ucs/" + ucId + "/evaluations"), assistant, Map.of("title", "X", "type", "TESTE",
			"dateTime", d.plusDays(20).toString(), "weight", 1), 403);
		call(get("/ucs/" + ucId + "/evaluations"), student, null, 200);
	}

	@Test @Order(5)
	void testCorrectionAndNotifications() throws Exception {
		mvc.perform(multipart("/evaluations/" + evalTestId + "/students/" + studentId + "/correction")
				.param("grade", "14.5").param("comments", "Bom").header("Authorization", assistant))
			.andExpect(status().isOk());
		mvc.perform(multipart("/evaluations/" + evalTestId + "/students/" + studentId + "/correction")
				.param("grade", "25").header("Authorization", assistant))
			.andExpect(status().isBadRequest());
		// Aluno não corrige
		mvc.perform(multipart("/evaluations/" + evalTestId + "/students/" + studentId + "/correction")
				.param("grade", "20").header("Authorization", student))
			.andExpect(status().isForbidden());

		JsonNode grades = call(get("/people/" + studentId + "/evaluations-with-grades"), student, null, 200);
		JsonNode t = null;
		for (JsonNode g : grades) if (g.get("id").asLong() == evalTestId) t = g;
		org.junit.jupiter.api.Assertions.assertEquals(14.5, t.get("grade").asDouble());

		// A nota só é notificada ao próprio aluno
		JsonNode mine = call(get("/notifications/user/" + studentId), student, null, 200);
		JsonNode theirs = call(get("/notifications/user/" + otherId), other, null, 200);
		org.junit.jupiter.api.Assertions.assertTrue(contains(mine, "GRADE_AVAILABLE"));
		org.junit.jupiter.api.Assertions.assertFalse(contains(theirs, "GRADE_AVAILABLE"));
		call(get("/notifications/user/" + otherId), student, null, 403);

		// Estado "lida" é por utilizador
		long newTestNotif = -1;
		for (JsonNode n : mine) if ("NEW_TEST".equals(n.get("notificationType").asText())) newTestNotif = n.get("id").asLong();
		call(put("/notifications/" + newTestNotif + "/read"), student, null, 200);
		for (JsonNode n : call(get("/notifications/user/" + otherId), other, null, 200)) {
			if (n.get("id").asLong() == newTestNotif) org.junit.jupiter.api.Assertions.assertFalse(n.get("isRead").asBoolean());
		}
	}

	private static boolean contains(JsonNode list, String type) {
		for (JsonNode n : list) if (type.equals(n.get("notificationType").asText())) return true;
		return false;
	}

	@Test @Order(6)
	void submissionsWithGroups() throws Exception {
		call(post("/ucs/" + ucId + "/groups"), regente,
			Map.of("groupName", "G1", "evaluationId", evalProjId, "membros", List.of(studentId, otherId)), 200);
		// O mesmo aluno não pode estar em dois grupos da mesma avaliação
		call(post("/ucs/" + ucId + "/groups"), regente,
			Map.of("groupName", "G2", "evaluationId", evalProjId, "membros", List.of(studentId)), 409);

		MockMultipartFile file = new MockMultipartFile("file", "../../etc/relatorio final.pdf",
			"application/pdf", "%PDF-1.4 conteudo".getBytes());
		JsonNode sub = json.readTree(mvc.perform(multipart("/evaluations/" + evalProjId + "/submissions").file(file)
				.header("Authorization", student))
			.andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
		submissionId = sub.get("id").asLong();
		org.junit.jupiter.api.Assertions.assertFalse(sub.get("fileName").asText().contains("/"));
		org.junit.jupiter.api.Assertions.assertFalse(sub.has("filePath"));

		MockMultipartFile bad = new MockMultipartFile("file", "virus.exe", "application/octet-stream", new byte[] { 1 });
		mvc.perform(multipart("/evaluations/" + evalProjId + "/submissions").file(bad).header("Authorization", student))
			.andExpect(status().isBadRequest());

		// Colega de grupo pode descarregar; docente também
		mvc.perform(get("/submissions/" + submissionId + "/download").header("Authorization", other))
			.andExpect(status().isOk()).andExpect(content().string("%PDF-1.4 conteudo"));
		call(put("/submissions/" + submissionId + "/grade"), student, Map.of("grade", 20), 403);
		call(put("/submissions/" + submissionId + "/grade"), assistant, Map.of("grade", 12, "comments", "ok"), 200);

		// Ambos os membros ficam com a nota do projeto; média da UC = (14.5*50 + 12*50)/100
		mvc.perform(get("/people/" + otherId + "/uc/" + ucId + "/average").header("Authorization", other))
			.andExpect(jsonPath("$.average").value(12.0));
		mvc.perform(get("/people/" + studentId + "/uc/" + ucId + "/average").header("Authorization", student))
			.andExpect(jsonPath("$.average").value(closeTo(13.25, 0.001)));
	}

	@Test @Order(7)
	void revisionFlow() throws Exception {
		long revId = call(post("/revision-requests"), student,
			Map.of("evaluationId", evalProjId, "reason", "Acho que a nota está errada"), 200).get("id").asLong();
		call(post("/revision-requests"), student, Map.of("evaluationId", evalProjId, "reason", "Outra vez"), 409);
		// Regente não pode concluir antes da aprovação
		call(post("/revision-requests/" + revId + "/complete"), regente, Map.of("newGrade", 15), 409);
		call(post("/revision-requests/" + revId + "/approve"), student, Map.of("approved", true), 403);
		JsonNode approved = call(post("/revision-requests/" + revId + "/approve"), assistant,
			Map.of("approved", true, "comments", "Faz sentido"), 200);
		org.junit.jupiter.api.Assertions.assertEquals(assistantId, approved.get("approvedByAssistantId").asLong());
		call(post("/revision-requests/" + revId + "/complete"), assistant, Map.of("newGrade", 15), 403);
		call(post("/revision-requests/" + revId + "/complete"), regente, Map.of("newGrade", 16, "comments", "Revisto"), 200);

		mvc.perform(get("/people/" + studentId + "/uc/" + ucId + "/average").header("Authorization", student))
			.andExpect(jsonPath("$.average").value(closeTo(15.25, 0.001)));
		mvc.perform(get("/ucs/" + ucId + "/statistics").header("Authorization", regente))
			.andExpect(status().isOk()).andExpect(jsonPath("$.totalStudents").value(2))
			.andExpect(jsonPath("$.approvalRate").value(100.0))
			.andExpect(jsonPath("$.reviewStatistics.approvedReviews").value(1));
		call(get("/ucs/" + ucId + "/statistics"), student, null, 403);
	}

	@Test @Order(8)
	void deleteEvaluationCascades() throws Exception {
		call(delete("/ucs/" + ucId + "/evaluations/" + evalProjId), assistant, null, 403);
		call(delete("/ucs/" + ucId + "/evaluations/" + evalProjId), regente, null, 200);
		call(get("/submissions/" + submissionId), regente, null, 404);
		call(delete("/ucs/" + ucId + "/evaluations/" + evalTestId), regente, null, 200);
	}

	@Test @Order(9)
	void bruteForceLockout() throws Exception {
		for (int i = 0; i < 3; i++) call(post("/auth/login"), null, Map.of("username", "u201", "password", "nope"), 401);
		call(post("/auth/login"), null, Map.of("username", "u201", "password", "password123"), 429);
	}
}
