package com.entrelinhas.reader.domain;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReaderRepository extends JpaRepository<Reader, UUID> {

	Optional<Reader> findByEmail(String email);

	boolean existsByEmail(String email);

}
