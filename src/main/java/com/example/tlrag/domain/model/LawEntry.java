package com.example.tlrag.domain.model;

/** penalty là null với đoạn không phải hành vi vi phạm. */
public record LawEntry(LawChunk chunk, Penalty penalty) {
}
