package com.example.tlrag.domain.model;

import java.util.List;

public record RetrievedLaw(String rewritten, List<LawDetail> sources) {
}
