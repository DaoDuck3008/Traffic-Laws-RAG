package com.example.tlrag.infrastructure.config;

import com.example.tlrag.domain.model.QuestionLimits;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class QuestionLimitsConfig {

    @Bean
    QuestionLimits questionLimits(@Value("${app.limits.daily-per-user}") int perUser,
            @Value("${app.limits.daily-total}") int total) {
        return new QuestionLimits(perUser, total);
    }
}
