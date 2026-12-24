package com.mibanco.transferencias_service.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Spring crea estos topics en Kafka al arrancar, si no existen. */
@Configuration
public class KafkaTopicsConfig {

    @Bean
    NewTopic topicSolicitadas() {
        return TopicBuilder.name("transferencias.solicitadas").partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic topicResultados() {
        return TopicBuilder.name("transferencias.resultados").partitions(3).replicas(1).build();
    }
}
