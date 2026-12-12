package com.entrelinhas.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import jakarta.servlet.http.Cookie;

import com.entrelinhas.TestcontainersConfiguration;
import com.entrelinhas.reader.domain.ReaderRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

/** Time is moved by editing the stored timestamps, so no test waits for real time. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RefreshTokenFlowTest {

	// Written out, not taken from the code: the cookie name is part of the API contract
	private static final String COOKIE = "refresh_token";

	private static final String EMAIL = "anna@example.com";

	private static final String PASSWORD = "cafe com leite na varanda";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ReaderRepository readers;

	@Autowired
	private RefreshTokenService refreshTokens;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private TransactionTemplate transaction;

	@BeforeEach
	void cleanDatabase() throws Exception {
		// Refresh tokens go with their reader (on delete cascade)
		readers.deleteAll();
		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "Anna", "email": "%s", "password": "%s"}
				""".formatted(EMAIL, PASSWORD))).andExpect(status().isCreated());
	}

	@Test
	void loginSetsTheRefreshCookieValidFor7Days_RN07() throws Exception {
		String setCookie = login().andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getHeader(HttpHeaders.SET_COOKIE);

		assertThat(setCookie).startsWith("refresh_token=")
			.contains("Path=/api/auth", "Max-Age=604800", "Secure", "HttpOnly", "SameSite=Strict");
	}

	@Test
	void registrationAlsoSetsTheRefreshCookie_RN07() throws Exception {
		jdbc.update("delete from refresh_tokens");

		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "Bia", "email": "bia@example.com", "password": "%s"}
				""".formatted(PASSWORD)))
			.andExpect(status().isCreated())
			.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")));
		assertThat(jdbc.queryForObject("select count(*) from refresh_tokens", Integer.class)).isOne();
	}

	@Test
	void refreshReturnsANewAccessTokenAndAnother7Days_RN07() throws Exception {
		String token = refreshTokenFrom(login());

		MockHttpServletResponse response = refresh(token).andExpect(status().isOk())
			.andExpect(jsonPath("$.expiresIn").value(3600))
			.andExpect(jsonPath("$.reader.email").value(EMAIL))
			.andReturn()
			.getResponse();

		String accessToken = JsonPath.read(response.getContentAsString(), "$.accessToken");
		mockMvc.perform(get("/api/readers/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
			.andExpect(status().isOk());
		Instant expiresAt = column(response.getCookie(COOKIE).getValue(), "expires_at", OffsetDateTime.class)
			.toInstant();
		assertThat(Duration.between(Instant.now(), expiresAt)).isBetween(Duration.ofDays(7).minusMinutes(1),
				Duration.ofDays(7));
	}

	@Test
	void databaseStoresOnlyTheTokenHash_RN07() throws Exception {
		String token = refreshTokenFrom(login());

		assertThat(jdbc.queryForList("select token_hash from refresh_tokens", String.class))
			.contains(RefreshTokenService.hash(token))
			.doesNotContain(token);
	}

	@Test
	void unknownMissingOrExpiredTokenIsRejected_RN07() throws Exception {
		refresh("not-a-real-token").andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"))
			.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));
		mockMvc.perform(post("/api/auth/refresh")).andExpect(status().isUnauthorized());

		String expired = refreshTokenFrom(login());
		jdbc.update("update refresh_tokens set expires_at = now() - interval '1 second' where token_hash = ?",
				RefreshTokenService.hash(expired));
		refresh(expired).andExpect(status().isUnauthorized());
	}

	@Test
	void refreshTokenWorksOnlyOnceAndItsReplacementStaysInTheFamily_RN08() throws Exception {
		String first = refreshTokenFrom(login());
		String second = refreshTokenFrom(refresh(first).andExpect(status().isOk()));

		assertThat(revokedReason(first)).isEqualTo("ROTATED");
		assertThat(column(second, "family_id", UUID.class)).isEqualTo(column(first, "family_id", UUID.class));
		refresh(second).andExpect(status().isOk());
	}

	@Test
	void reusedTokenRevokesItsFamilyButNotOtherDevices_RN09() throws Exception {
		String stolen = refreshTokenFrom(login());
		String current = refreshTokenFrom(refresh(stolen).andExpect(status().isOk()));
		String otherDevice = refreshTokenFrom(login());
		replacedSecondsAgo(stolen, 31);

		refresh(stolen).andExpect(status().isUnauthorized())
			.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));

		assertThat(revokedReason(current)).isEqualTo("REUSE");
		assertThat(revokedReason(stolen)).isEqualTo("ROTATED");
		refresh(current).andExpect(status().isUnauthorized());
		refresh(otherDevice).andExpect(status().isOk());
	}

	@Test
	void tokenReplacedWithin30SecondsIsRefusedWithoutRevokingTheFamily_RN09() throws Exception {
		String first = refreshTokenFrom(login());
		String second = refreshTokenFrom(refresh(first).andExpect(status().isOk()));
		replacedSecondsAgo(first, 29);

		// No Set-Cookie: clearing it would log out the tab that already got the new one
		refresh(first).andExpect(status().isUnauthorized()).andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));

		refresh(second).andExpect(status().isOk());
	}

	@Test
	void concurrentRefreshesWithTheSameTokenRotateItOnlyOnce_RN09() throws Exception {
		String token = refreshTokenFrom(login());
		Callable<Integer> attempt = () -> refresh(token).andReturn().getResponse().getStatus();

		List<Integer> statuses;
		try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
			List<Future<Integer>> results = executor.invokeAll(List.of(attempt, attempt));
			statuses = results.stream().map(RefreshTokenFlowTest::await).toList();
		}

		assertThat(statuses).containsExactlyInAnyOrder(200, 401);
		assertThat(jdbc.queryForObject("select count(*) from refresh_tokens where revoked_reason = 'REUSE'",
				Integer.class))
			.isZero();
	}

	@Test
	void reuseAlsoRevokesATokenFromARotationStillInProgress_RN09() throws Exception {
		String stolen = refreshTokenFrom(login());
		String current = refreshTokenFrom(refresh(stolen).andExpect(status().isOk()));
		replacedSecondsAgo(stolen, 31);
		CountDownLatch rotated = new CountDownLatch(1);
		CountDownLatch commit = new CountDownLatch(1);

		try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
			// The legitimate rotation creates its new token and holds the commit open
			Future<String> newest = executor.submit(() -> transaction.execute(status -> {
				var rotation = (RefreshTokenService.Rotation.Rotated) refreshTokens.rotate(current);
				rotated.countDown();
				await(commit);
				return rotation.refreshToken();
			}));
			rotated.await();
			Future<?> reuse = executor.submit(() -> refreshTokens.rotate(stolen));
			// Without the family lock, the reuse check finishes in this time and misses
			// the
			// uncommitted token; with it, the check waits for the commit
			Thread.sleep(500);
			commit.countDown();
			await(reuse);

			assertThat(revokedReason(await(newest))).isEqualTo("REUSE");
		}
	}

	@Test
	void logoutRevokesTheTokenAndClearsTheCookie_RN10() throws Exception {
		String token = refreshTokenFrom(login());
		String otherDevice = refreshTokenFrom(login());

		mockMvc.perform(post("/api/auth/logout").cookie(new Cookie(COOKIE, token)))
			.andExpect(status().isNoContent())
			.andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));

		assertThat(revokedReason(token)).isEqualTo("LOGOUT");
		refresh(token).andExpect(status().isUnauthorized());
		refresh(otherDevice).andExpect(status().isOk());
	}

	@Test
	void logoutWithAReplacedTokenEndsTheWholeSession_RN10() throws Exception {
		// A lost response: the browser kept the old token, and the new one never reached
		// it
		String kept = refreshTokenFrom(login());
		String neverReceived = refreshTokenFrom(refresh(kept).andExpect(status().isOk()));

		mockMvc.perform(post("/api/auth/logout").cookie(new Cookie(COOKIE, kept))).andExpect(status().isNoContent());

		assertThat(revokedReason(neverReceived)).isEqualTo("LOGOUT");
		assertThat(revokedReason(kept)).isEqualTo("ROTATED");
		refresh(neverReceived).andExpect(status().isUnauthorized());
	}

	@Test
	void logoutWithoutAValidTokenStillSucceeds_RN10() throws Exception {
		mockMvc.perform(post("/api/auth/logout")).andExpect(status().isNoContent());
		mockMvc.perform(post("/api/auth/logout").cookie(new Cookie(COOKIE, "unknown")))
			.andExpect(status().isNoContent());
	}

	@Test
	void cleanupDeletesOnlyExpiredTokens_RN07() throws Exception {
		String expired = refreshTokenFrom(login());
		String revokedButValid = refreshTokenFrom(login());
		String valid = refreshTokenFrom(refresh(revokedButValid).andExpect(status().isOk()));
		jdbc.update("update refresh_tokens set expires_at = now() - interval '1 second' where token_hash = ?",
				RefreshTokenService.hash(expired));

		List<String> before = jdbc.queryForList("select token_hash from refresh_tokens", String.class);

		refreshTokens.deleteExpired();

		assertThat(jdbc.queryForList("select token_hash from refresh_tokens", String.class))
			.containsExactlyInAnyOrderElementsOf(
					before.stream().filter(hash -> !hash.equals(RefreshTokenService.hash(expired))).toList())
			.contains(RefreshTokenService.hash(revokedButValid), RefreshTokenService.hash(valid));
	}

	private ResultActions login() throws Exception {
		return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
				{"email": "%s", "password": "%s"}
				""".formatted(EMAIL, PASSWORD)));
	}

	private ResultActions refresh(String token) throws Exception {
		return mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie(COOKIE, token)));
	}

	private static String refreshTokenFrom(ResultActions result) {
		return result.andReturn().getResponse().getCookie(COOKIE).getValue();
	}

	private void replacedSecondsAgo(String token, int seconds) {
		jdbc.update("update refresh_tokens set revoked_at = now() - make_interval(secs => ?) where token_hash = ?",
				seconds, RefreshTokenService.hash(token));
	}

	private String revokedReason(String token) {
		return column(token, "revoked_reason", String.class);
	}

	private <T> T column(String token, String column, Class<T> type) {
		return jdbc.queryForObject("select " + column + " from refresh_tokens where token_hash = ?", type,
				RefreshTokenService.hash(token));
	}

	private static void await(CountDownLatch latch) {
		try {
			latch.await();
		}
		catch (InterruptedException ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static <T> T await(Future<T> future) {
		try {
			return future.get();
		}
		catch (Exception ex) {
			throw new IllegalStateException(ex);
		}
	}

}
