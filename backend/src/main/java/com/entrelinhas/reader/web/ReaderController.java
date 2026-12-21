package com.entrelinhas.reader.web;

import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.entrelinhas.reader.domain.ReaderService;

@RestController
@RequestMapping("/api/readers")
@Tag(name = "Readers")
@RequiredArgsConstructor
public class ReaderController {

	private final ReaderService readerService;

	@GetMapping("/me")
	@Operation(summary = "The logged-in reader")
	@SecurityRequirement(name = "bearer")
	public ReaderResponse me(@AuthenticationPrincipal Jwt jwt) {
		return ReaderResponse.from(readerService.findById(UUID.fromString(jwt.getSubject())));
	}

}
