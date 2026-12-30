package com.example.app;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
// <tech:redis>
import org.testcontainers.containers.GenericContainer;
// </tech:redis>
import org.testcontainers.mysql.MySQLContainer;

/**
 * Chạy app thật với MySQL trong container.
 *
 * Container bật một lần và dùng chung cho mọi class test. Không
 * dùng @Container, vì
 * nó tắt container sau mỗi class trong khi Spring vẫn giữ lại context đang trỏ
 * vào
 * container đó.
 */
@SpringBootTest(properties = "app.security.jwt.secret=test-secret-test-secret-test-secret")
abstract class AbstractIntegrationTest {

    @ServiceConnection
    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4");

    // <tech:redis>
    @ServiceConnection(name = "redis")
    static final GenericContainer<?> REDIS = new GenericContainer<>("redis:8").withExposedPorts(6379);
    // </tech:redis>

    static {
        MYSQL.start();
        // <tech:redis>
        REDIS.start();
        // </tech:redis>
    }
}
