package com.entrelinhas.auth.domain;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Password rules from NIST SP 800-63B-4: length matters, composition rules do not, and
 * well-known passwords are refused.
 */
@Component
public class PasswordPolicy {

	static final int MIN_LENGTH = 15;

	static final int MAX_LENGTH = 64;

	// BCrypt ignores everything after 72 bytes, and NIST forbids truncating passwords
	static final int MAX_BYTES = 72;

	private static final String SERVICE_NAME = "entrelinhas";

	private static final int MIN_EMAIL_PART_LENGTH = 4;

	private static final int MAX_REPEATED_UNIT = 4;

	private static final List<String> SEQUENCES = List.of("abcdefghijklmnopqrstuvwxyz", "0123456789",
			"qwertyuiopasdfghjklzxcvbnm");

	private final Set<String> commonPasswords;

	public PasswordPolicy() {
		this(new ClassPathResource("security/common-passwords.txt"));
	}

	PasswordPolicy(Resource commonPasswordsList) {
		this.commonPasswords = load(commonPasswordsList);
	}

	/** NFC, so the same visible password always produces the same hash. */
	public static String normalize(String password) {
		return Normalizer.normalize(password, Normalizer.Form.NFC);
	}

	public void check(String password, String email) {
		int length = password.codePointCount(0, password.length());
		if (length < MIN_LENGTH) {
			throw new InvalidPasswordException(PasswordViolation.TOO_SHORT);
		}
		if (length > MAX_LENGTH || !fitsInBcrypt(password)) {
			throw new InvalidPasswordException(PasswordViolation.TOO_LONG);
		}

		String lower = password.toLowerCase(Locale.ROOT);
		String compact = lower.replaceAll("\\s+", "");
		if (commonPasswords.contains(lower) || commonPasswords.contains(compact)) {
			throw new InvalidPasswordException(PasswordViolation.TOO_COMMON);
		}

		if (containsPersonalData(compact, email)) {
			throw new InvalidPasswordException(PasswordViolation.CONTAINS_PERSONAL_DATA);
		}
		if (isPredictable(compact)) {
			throw new InvalidPasswordException(PasswordViolation.PREDICTABLE);
		}
	}

	static boolean fitsInBcrypt(String password) {
		return password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
	}

	private static boolean containsPersonalData(String compact, String email) {
		if (compact.contains(SERVICE_NAME)) {
			return true;
		}
		String localPart = email.substring(0, Math.max(email.indexOf('@'), 0));
		return compact.contains(email) || (localPart.length() >= MIN_EMAIL_PART_LENGTH && compact.contains(localPart));
	}

	// A repeated character or short pattern, or a run along the alphabet, digits or
	// keyboard
	private static boolean isPredictable(String compact) {
		for (int unit = 1; unit <= MAX_REPEATED_UNIT; unit++) {
			if (isRepetitionOf(compact, unit)) {
				return true;
			}
		}
		for (String sequence : SEQUENCES) {
			String forward = sequence.repeat(compact.length() / sequence.length() + 2);
			String backward = new StringBuilder(forward).reverse().toString();
			if (forward.contains(compact) || backward.contains(compact)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isRepetitionOf(String text, int unitLength) {
		if (text.length() < unitLength * 2) {
			return false;
		}
		for (int i = unitLength; i < text.length(); i++) {
			if (text.charAt(i) != text.charAt(i - unitLength)) {
				return false;
			}
		}
		return true;
	}

	private static Set<String> load(Resource resource) {
		try (BufferedReader reader = new BufferedReader(
				new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
			return reader.lines()
				.map(String::strip)
				.filter(line -> !line.isEmpty() && !line.startsWith("#"))
				.map(line -> line.toLowerCase(Locale.ROOT))
				.collect(Collectors.toUnmodifiableSet());
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Could not load the common passwords list", ex);
		}
	}

}
