package com.example.app;

import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.persistence.type=jpa")
class ProductApiJpaTest extends AbstractProductApiTest {
}
