package com.example.tlrag.domain.model;

import java.time.Duration;

public record TokenLifetimes(Duration access, Duration refresh) {
}
