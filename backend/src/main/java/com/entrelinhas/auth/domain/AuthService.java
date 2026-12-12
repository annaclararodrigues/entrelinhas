package com.entrelinhas.auth.domain;

import jakarta.annotation.PostConstruct;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.entrelinhas.reader.domain.Reader;
import com.entrelinhas.reader.domain.ReaderRepository;
import com.entrelinhas.reader.domain.ReaderModel;

/**
 * No {@code @Transactional}: each repository call already runs in its own transaction,
 * and a surrounding one would hold a database connection while BCrypt works (~100 ms).
 */
@Service
@RequiredArgsConstructor
public class AuthService {

	private final ReaderRepository readers;

	private final PasswordEncoder passwordEncoder;

	private final PasswordPolicy passwordPolicy;

	private final AccessTokenService accessTokens;

	// Checked when the email does not exist, so a failed login takes the same time either
	// way
	private String dummyHash;

	@PostConstruct
	void prepareDummyHash() {
		this.dummyHash = passwordEncoder.encode("timing-protection-placeholder");
	}

	public AuthSession register(String name, String email, String rawPassword) {
		String password = PasswordPolicy.normalize(rawPassword);
		passwordPolicy.check(password, email);

		if (readers.existsByEmail(email)) {
			throw new EmailAlreadyRegisteredException();
		}
		Reader reader = new Reader(name, email, passwordEncoder.encode(password));
		try {
			readers.saveAndFlush(reader);
		}
		catch (DataIntegrityViolationException ex) {
			// Two simultaneous registrations with the same email
			throw new EmailAlreadyRegisteredException();
		}
		return startSession(reader);
	}

	public AuthSession login(String email, String rawPassword) {
		String password = PasswordPolicy.normalize(rawPassword);
		Reader reader = readers.findByEmail(email).orElse(null);
		// Past 72 bytes BCrypt would compare only the start, so a longer password never
		// matches
		boolean matches = PasswordPolicy.fitsInBcrypt(password)
				&& passwordEncoder.matches(password, reader != null ? reader.getPasswordHash() : dummyHash);

		if (reader == null || !matches) {
			throw new InvalidCredentialsException();
		}
		return startSession(reader);
	}

	private AuthSession startSession(Reader reader) {
		return new AuthSession(accessTokens.issue(reader.getId()), ReaderModel.from(reader));
	}

}
