package com.luxurycars.infrastructure.config;

import com.luxurycars.adapters.gateway.CarRepositoryGateway;
import com.luxurycars.adapters.gateway.PaymentGateway;
import com.luxurycars.domain.entity.Car;
import com.luxurycars.usecase.ListAvailableCarsUseCase;
import com.luxurycars.usecase.ProcessPaymentUseCase;
import com.luxurycars.usecase.RentCarUseCase;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class BeanConfiguration {
    @Bean
    ListAvailableCarsUseCase listAvailableCarsUseCase(CarRepositoryGateway cars) {
        return new ListAvailableCarsUseCase(cars);
    }

    @Bean
    RentCarUseCase rentCarUseCase(CarRepositoryGateway cars) {
        return new RentCarUseCase(cars);
    }

    @Bean
    ProcessPaymentUseCase processPaymentUseCase(CarRepositoryGateway cars, PaymentGateway payments,
                                               RentCarUseCase rentCar) {
        return new ProcessPaymentUseCase(cars, payments, rentCar);
    }

    @Bean
    CommandLineRunner seedInitialData(CarRepositoryGateway cars) {
        return args -> cars.seedInitialData(List.of(
                car("Ferrari", "488 GTB", 2019, "4800.00", "photo-1592198084033-aade902d1aae"),
                car("Lamborghini", "Huracán EVO", 2024, "5500.00", "photo-1544829099-b9a0c07fad1a"),
                car("Rolls-Royce", "Ghost", 2024, "6200.00", "photo-1719410829263-07b996aa68a8"),
                car("Porsche", "911 Carrera", 2024, "3200.00", "photo-1624880056139-d1212d7ff347")
        ));
    }

    private Car car(String brand, String model, int year, String price, String photo) {
        // Fotos ilustrativas do Unsplash. Ghost: Riyas Mohammed (JF-oNn2kHJY).
        // 911: Idzard Schiphof (bhuyaZftOB8). Imagens e Bootstrap requerem internet.
        return new Car(null, brand, model, year, new BigDecimal(price),
                "https://images.unsplash.com/" + photo + "?auto=format&fit=crop&w=1000&q=85", true);
    }

    /** Protecao basica para o demonstrador, sem adicionar Spring Security ao pom. */
    @Bean
    OncePerRequestFilter requestProtectionFilter() {
        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                            FilterChain chain) throws ServletException, IOException {
                response.setHeader("X-Content-Type-Options", "nosniff");
                response.setHeader("X-Frame-Options", "DENY");
                response.setHeader("Referrer-Policy", "same-origin");
                response.setHeader("Cache-Control", "no-store");
                HttpSession session = request.getSession();
                synchronized (session) {
                    if (session.getAttribute("csrfToken") == null) {
                        session.setAttribute("csrfToken", UUID.randomUUID().toString());
                    }
                }
                if (!List.of("GET", "HEAD", "OPTIONS").contains(request.getMethod())) {
                    String expected = (String) session.getAttribute("csrfToken");
                    String supplied = request.getParameter("_csrf");
                    if (supplied == null || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                            supplied.getBytes(StandardCharsets.UTF_8))) {
                        response.sendError(403, "Sessão expirada. Atualize a página e tente novamente.");
                        return;
                    }
                }
                chain.doFilter(request, response);
            }
        };
    }
}
