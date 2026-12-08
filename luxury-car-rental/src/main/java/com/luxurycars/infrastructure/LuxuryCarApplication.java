package com.luxurycars.infrastructure;

import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.luxurycars")
public class LuxuryCarApplication {
    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(LuxuryCarApplication.class);
        // Defaults aqui para manter exatamente os caminhos de arquivos solicitados.
        // Variaveis SPRING_* / SERVER_* e argumentos --chave=valor podem sobrescrever.
        application.setDefaultProperties(Map.ofEntries(
                Map.entry("spring.application.name", "luxury-car-rental"),
                Map.entry("server.port", "8080"),
                Map.entry("spring.datasource.url", "jdbc:h2:mem:luxurycars;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000"),
                Map.entry("spring.datasource.username", "sa"),
                Map.entry("spring.jpa.hibernate.ddl-auto", "create-drop"),
                Map.entry("spring.jpa.open-in-view", "false"),
                Map.entry("spring.h2.console.enabled", "false"),
                Map.entry("server.error.include-message", "never"),
                Map.entry("server.error.include-stacktrace", "never"),
                Map.entry("server.servlet.session.timeout", "30m"),
                Map.entry("server.servlet.session.tracking-modes", "cookie"),
                Map.entry("server.servlet.session.cookie.http-only", "true"),
                Map.entry("server.servlet.session.cookie.same-site", "lax"),
                Map.entry("server.tomcat.max-http-form-post-size", "16KB")
        ));
        application.run(args);
    }
}
