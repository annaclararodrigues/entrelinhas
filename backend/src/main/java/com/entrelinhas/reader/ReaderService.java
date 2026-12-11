package com.entrelinhas.reader;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.entrelinhas.shared.error.ResourceNotFoundException;

@Service
@RequiredArgsConstructor
public class ReaderService {

	private final ReaderRepository readers;

	@Transactional(readOnly = true)
	public ReaderResponse findById(UUID id) {
		return readers.findById(id)
			.map(ReaderResponse::from)
			.orElseThrow(() -> new ResourceNotFoundException("Reader", id));
	}

}
