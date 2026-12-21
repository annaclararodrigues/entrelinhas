package com.entrelinhas.auth.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.entrelinhas.TestcontainersConfiguration;
import com.entrelinhas.reader.domain.Reader;
import com.entrelinhas.reader.domain.ReaderRepository;
import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthFlowTest {

	private static final String PASSWORD = "cafe com leite na varanda";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ReaderRepository readers;

	@Autowired
	private JwtEncoder jwtEncoder;

	@BeforeEach
	void cleanDatabase() {
		readers.deleteAll();
	}

	@Test
	void registrationLogsTheReaderInRightAway_RN05() throws Exception {
		String body = register("Anna Clara", "anna@example.com", PASSWORD).andExpect(status().isCreated())
			.andExpect(header().string(HttpHeaders.LOCATION, "/api/readers/me"))
			.andExpect(jsonPath("$.tokenType").value("Bearer"))
			.andExpect(jsonPath("$.expiresIn").value(3600))
			.andExpect(jsonPath("$.reader.name").value("Anna Clara"))
			.andExpect(jsonPath("$.reader.email").value("anna@example.com"))
			.andReturn()
			.getResponse()
			.getContentAsString();

		String token = JsonPath.read(body, "$.accessToken");
		mockMvc.perform(get("/api/readers/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value("anna@example.com"))
			.andExpect(jsonPath("$.createdAt").exists());
	}

	@Test
	void nameMustHave2To100CharactersIgnoringSurroundingSpaces_RN01() throws Exception {
		register(" A ", "anna@example.com", PASSWORD).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("name"));
		register("  Anna  ", "anna@example.com", PASSWORD).andExpect(status().isCreated())
			.andExpect(jsonPath("$.reader.name").value("Anna"));
	}

	@Test
	void emailIsStoredNormalized_RN02() throws Exception {
		register("Anna", "  Anna.Clara@Example.COM ", PASSWORD).andExpect(status().isCreated())
			.andExpect(jsonPath("$.reader.email").value("anna.clara@example.com"));

		assertThat(readers.findByEmail("anna.clara@example.com")).isPresent();
	}

	@Test
	void invalidEmailIsRejected_RN02() throws Exception {
		register("Anna", "not-an-email", PASSWORD).andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.errors[0].field").value("email"));
	}

	@Test
	void databaseRefusesAnEmailThatWasNotNormalized_RN02() {
		Reader reader = new Reader("Anna", "Anna@Example.com", "{bcrypt}hash");

		assertThatThrownBy(() -> readers.saveAndFlush(reader)).isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void emailAlreadyRegisteredIsRejectedRegardlessOfCase_RN03() throws Exception {
		register("Anna", "anna@example.com", PASSWORD).andExpect(status().isCreated());

		register("Outra Anna", "ANNA@example.com", PASSWORD).andExpect(status().isConflict())
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value("EMAIL_ALREADY_REGISTERED"))
			.andExpect(jsonPath("$.errors[0].field").value("email"));
	}

	@Test
	void weakPasswordIsRejectedWithTheReason_RN04() throws Exception {
		register("Anna", "anna@example.com", "curta demais").andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("PASSWORD_TOO_SHORT"))
			.andExpect(jsonPath("$.errors[0].field").value("password"));
	}

	@Test
	void onlyTheHashIsStoredWithItsAlgorithm_RN04() throws Exception {
		register("Anna", "anna@example.com", PASSWORD).andExpect(status().isCreated());

		String hash = readers.findByEmail("anna@example.com").orElseThrow().getPasswordHash();
		assertThat(hash).startsWith("{bcrypt}").doesNotContain(PASSWORD);
	}

	@Test
	void passwordWithEmailIsRejected_RN12() throws Exception {
		register("Anna", "annaclara@example.com", "eu sou annaclara e leio muito").andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("PASSWORD_CONTAINS_PERSONAL_DATA"));
	}

	@Test
	void loginReturnsATokenForValidCredentials() throws Exception {
		register("Anna", "anna@example.com", PASSWORD).andExpect(status().isCreated());

		login(" Anna@Example.com", PASSWORD).andExpect(status().isOk())
			.andExpect(jsonPath("$.accessToken").isNotEmpty())
			.andExpect(jsonPath("$.reader.email").value("anna@example.com"));
	}

	@Test
	void wrongPasswordAndUnknownEmailGetTheSameAnswer_RN06() throws Exception {
		register("Anna", "anna@example.com", PASSWORD).andExpect(status().isCreated());

		String wrongPassword = login("anna@example.com", "outra senha bem comprida")
			.andExpect(status().isUnauthorized())
			.andReturn()
			.getResponse()
			.getContentAsString();
		String unknownEmail = login("ninguem@example.com", PASSWORD).andExpect(status().isUnauthorized())
			.andReturn()
			.getResponse()
			.getContentAsString();

		assertThat(wrongPassword).isEqualTo(unknownEmail).contains("INVALID_CREDENTIALS");
	}

	@Test
	void protectedRouteWithoutTokenReturns401ProblemDetails_RN11() throws Exception {
		mockMvc.perform(get("/api/readers/me"))
			.andExpect(status().isUnauthorized())
			.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")))
			.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.status").value(401))
			.andExpect(jsonPath("$.detail").value("Authentication is required"));
	}

	@Test
	void loginComparesThePasswordBeyond72Bytes_RN04() throws Exception {
		// 64 characters and 72 bytes: the longest password allowed, and all BCrypt reads
		String longest = "ã".repeat(8) + "caminhando devagar pela beira do rio azul ao entardecer!";
		register("Anna", "anna@example.com", longest).andExpect(status().isCreated());

		login("anna@example.com", longest + " e mais um pouco").andExpect(status().isUnauthorized());
	}

	@Test
	void expiredTokenIsRejected_RN07() throws Exception {
		String expired = sign(jwtEncoder, Instant.now().minusSeconds(3600));

		mockMvc.perform(get("/api/readers/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + expired))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.detail").value("Authentication is required"));
	}

	@Test
	void malformedOrForgedTokenIsRejected_RN11() throws Exception {
		JwtEncoder anotherKey = new NimbusJwtEncoder(
				new ImmutableSecret<>("a-different-secret-of-at-least-32-bytes".getBytes(StandardCharsets.UTF_8)));
		String forged = sign(anotherKey, Instant.now().plusSeconds(3600));

		for (String token : List.of("not.a.token", forged)) {
			mockMvc.perform(get("/api/readers/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isUnauthorized());
		}
	}

	@Test
	void healthAndApiDocsStayPublic_RN11() throws Exception {
		mockMvc.perform(get("/api/health")).andExpect(status().isOk());
		mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
		mockMvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
	}

	// Valid in every way except possibly the key or the expiration
	private static String sign(JwtEncoder encoder, Instant expiresAt) {
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.issuer("entrelinhas")
			.subject(UUID.randomUUID().toString())
			.issuedAt(expiresAt.minusSeconds(3600))
			.expiresAt(expiresAt)
			.build();
		return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
			.getTokenValue();
	}

	private ResultActions register(String name, String email, String password) throws Exception {
		return mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "%s", "email": "%s", "password": "%s"}
				""".formatted(name, email, password)));
	}

	private ResultActions login(String email, String password) throws Exception {
		return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
				{"email": "%s", "password": "%s"}
				""".formatted(email, password)));
	}

}
