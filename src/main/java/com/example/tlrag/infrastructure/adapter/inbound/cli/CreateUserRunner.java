package com.example.tlrag.infrastructure.adapter.inbound.cli;

import com.example.tlrag.application.port.inbound.UserAccountUseCase;
import com.example.tlrag.domain.exception.DomainException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

/** Được gọi từ scripts/CreateUser.java. Xong việc thì tắt app. */
@Component
@ConditionalOnProperty("app.create-user.username")
class CreateUserRunner implements ApplicationRunner {

    private final UserAccountUseCase accounts;
    private final ApplicationContext context;
    private final String username;
    private final String password;

    CreateUserRunner(UserAccountUseCase accounts, ApplicationContext context,
            @Value("${app.create-user.username}") String username,
            // đi qua biến môi trường để không nằm trong lịch sử lệnh hay danh sách tiến trình
            @Value("${APP_CREATE_USER_PASSWORD:}") String password) {
        this.accounts = accounts;
        this.context = context;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        int exitCode = 0;
        try {
            boolean created = accounts.createOrResetPassword(username, password);
            System.out.println("KET_QUA " + (created ? "CREATED" : "RESET"));
        } catch (DomainException e) {
            System.out.println("KET_QUA ERROR " + e.getMessage());
            exitCode = 1;
        }
        int code = exitCode;
        System.exit(SpringApplication.exit(context, () -> code));
    }
}
