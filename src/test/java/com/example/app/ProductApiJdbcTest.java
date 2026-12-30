package com.example.app;

import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.persistence.type=jdbc")
class ProductApiJdbcTest extends AbstractProductApiTest {
}
