package com.techchallenge.oficina.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Habilita o {@code @Async}, usado para enviar e-mails sem segurar a resposta da API. */
@Configuration
@EnableAsync
public class AsyncConfig {
}
