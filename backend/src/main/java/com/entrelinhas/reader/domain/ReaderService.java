package com.entrelinhas.reader.domain;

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
	public ReaderModel findById(UUID id) {
		return readers.findById(id)
			.map(ReaderModel::from)
			.orElseThrow(() -> new ResourceNotFoundException("Reader", id));
	}

}
