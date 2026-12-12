package com.entrelinhas.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ByteArrayResource;

class PasswordPolicyTest {

	private static final String EMAIL = "anna.clara@example.com";

	private final PasswordPolicy policy = new PasswordPolicy(new ByteArrayResource("""
			# comment lines are ignored
			correcthorsebatterystaple
			""".getBytes(StandardCharsets.UTF_8)));

	@Test
	void acceptsALongPassphraseWithoutSymbolsOrNumbers_RN04() {
		assertThatCode(() -> policy.check("cafe com leite na varanda", EMAIL)).doesNotThrowAnyException();
	}

	@Test
	void rejectsPasswordShorterThan15Characters_RN04() {
		assertViolation("Senha123!@#$%^", PasswordViolation.TOO_SHORT);
	}

	@Test
	void countsEachUnicodeCharacterOnce_RN04() {
		// 15 characters, but 30 bytes in UTF-8: still long enough
		assertThatCode(() -> policy.check("ççççç ãããã éééé", EMAIL)).doesNotThrowAnyException();
	}

	@Test
	void rejectsPasswordLongerThan64Characters_RN04() {
		assertViolation("a quiet morning by the river ".repeat(3), PasswordViolation.TOO_LONG);
	}

	@Test
	void rejectsPasswordOver72BytesEvenWithin64Characters_RN04() {
		// 40 characters, but 80 bytes: BCrypt would silently ignore the end
		assertViolation("ã".repeat(20) + "é".repeat(20), PasswordViolation.TOO_LONG);
	}

	@Test
	void rejectsPasswordFromTheCommonList_RN12() {
		assertViolation("CorrectHorseBatteryStaple", PasswordViolation.TOO_COMMON);
	}

	@Test
	void rejectsCommonPasswordEvenWithSpaces_RN12() {
		assertViolation("Correct Horse Battery Staple", PasswordViolation.TOO_COMMON);
	}

	@Test
	void bundledListRejectsLongCommonPasswords_RN12() {
		PasswordPolicy bundled = new PasswordPolicy();

		assertThatThrownBy(() -> bundled.check("1qaz2wsx3edc4rfv", EMAIL)).isInstanceOfSatisfying(
				InvalidPasswordException.class,
				(ex) -> assertThat(ex.getViolation()).isEqualTo(PasswordViolation.TOO_COMMON));
	}

	@ParameterizedTest
	@ValueSource(strings = { "meu entrelinhas favorito", "anna.clara@example.com!!", "eu sou anna.clara e leio" })
	void rejectsPasswordWithServiceNameOrEmail_RN12(String password) {
		assertViolation(password, PasswordViolation.CONTAINS_PERSONAL_DATA);
	}

	@ParameterizedTest
	@ValueSource(strings = { "aaaaaaaaaaaaaaaa", "abababababababab", "123456789012345", "abcdefghijklmnop",
			"qwertyuiopasdfgh", "ponmlkjihgfedcba", "1234 5678 9012 345" })
	void rejectsRepetitionsAndSequences_RN12(String password) {
		assertViolation(password, PasswordViolation.PREDICTABLE);
	}

	@Test
	void normalizesToNfcSoAccentsMatchHoweverTheyWereTyped() {
		String composed = "café";
		String decomposed = "café";
		assertThat(PasswordPolicy.normalize(decomposed)).isEqualTo(composed);
	}

	private void assertViolation(String password, PasswordViolation expected) {
		assertThatThrownBy(() -> policy.check(PasswordPolicy.normalize(password), EMAIL)).isInstanceOfSatisfying(
				InvalidPasswordException.class, ex -> assertThat(ex.getViolation()).isEqualTo(expected));
	}

}
