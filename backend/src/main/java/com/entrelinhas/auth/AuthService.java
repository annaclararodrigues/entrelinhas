package com.entrelinhas.auth;

import jakarta.annotation.PostConstruct;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.entrelinhas.reader.Reader;
import com.entrelinhas.reader.ReaderRepository;
import com.entrelinhas.reader.ReaderResponse;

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

	public AuthResponse register(RegisterRequest request) {
		String password = PasswordPolicy.normalize(request.password());
		passwordPolicy.check(password, request.email());

		if (readers.existsByEmail(request.email())) {
			throw new EmailAlreadyRegisteredException();
		}
		Reader reader = new Reader(request.name(), request.email(), passwordEncoder.encode(password));
		try {
			readers.saveAndFlush(reader);
		}
		catch (DataIntegrityViolationException ex) {
			// Two simultaneous registrations with the same email
			throw new EmailAlreadyRegisteredException();
		}
		return AuthResponse.of(accessTokens.issue(reader), ReaderResponse.from(reader));
	}

	public AuthResponse login(LoginRequest request) {
		String password = PasswordPolicy.normalize(request.password());
		Reader reader = readers.findByEmail(request.email()).orElse(null);
		// Past 72 bytes BCrypt would compare only the start, so a longer password never
		// matches
		boolean matches = PasswordPolicy.fitsInBcrypt(password)
				&& passwordEncoder.matches(password, reader != null ? reader.getPasswordHash() : dummyHash);

		if (reader == null || !matches) {
			throw new InvalidCredentialsException();
		}
		return AuthResponse.of(accessTokens.issue(reader), ReaderResponse.from(reader));
	}

}
