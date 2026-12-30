package com.example.app.infrastructure.adapter.inbound.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.core.JacksonException;

/**
 * Lỗi thì thử lại 2 lần, cách nhau 1 giây, rồi đưa message vào topic có đuôi
 * "-dlt".
 */
@Configuration(proxyBeanMethods = false)
class KafkaConsumerConfig {

    private static final int PARTITIONS = 3;

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaOperations<?, ?> operations) {
        var handler = new DefaultErrorHandler(
                new DeadLetterPublishingRecoverer(operations), new FixedBackOff(1000, 2));
        // message sai định dạng thì thử lại cũng vô ích, đưa thẳng vào dead-letter
        // topic
        handler.addNotRetryableExceptions(JacksonException.class);
        return handler;
    }

    /** Dead-letter topic cần ít nhất bằng số partition của topic gốc. */
    @Bean
    @ConditionalOnProperty(name = "app.kafka.consumer.enabled", havingValue = "true")
    KafkaAdmin.NewTopics productTopics(@Value("${app.kafka.product-topic}") String topic) {
        return new KafkaAdmin.NewTopics(newTopic(topic), newTopic(topic + "-dlt"));
    }

    private static NewTopic newTopic(String name) {
        return TopicBuilder.name(name).partitions(PARTITIONS).replicas(1).build();
    }
}
