package com.luxurycars.adapters.controller;

import com.luxurycars.domain.entity.Car;
import com.luxurycars.domain.entity.Payment;
import com.luxurycars.domain.entity.PaymentMethod;
import com.luxurycars.domain.entity.PaymentStatus;
import com.luxurycars.usecase.ListAvailableCarsUseCase;
import com.luxurycars.usecase.ProcessPaymentUseCase;
import jakarta.servlet.http.HttpSession;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;

@Controller
@RequiredArgsConstructor
public class CarWebController {
    private static final String CHECKOUTS = "luxuryCheckouts";
    private static final int MAX_CHECKOUTS_PER_SESSION = 64;
    private final ListAvailableCarsUseCase cars;
    private final ProcessPaymentUseCase payments;

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("cars", cars.execute());
        return "index";
    }

    @GetMapping("/checkout/{carId}")
    public String checkout(@PathVariable Long carId, HttpSession session, Model model) {
        Car car = cars.findById(carId);
        if (!car.isAvailable()) {
            throw new IllegalStateException("Este carro já foi alugado.");
        }
        synchronized (session) {
            Map<String, CheckoutAttempt> attempts = attempts(session);
            if (attempts.size() >= MAX_CHECKOUTS_PER_SESSION) {
                throw new IllegalStateException("Limite de checkouts desta sessão atingido. Tente mais tarde.");
            }
            String token = UUID.randomUUID().toString();
            attempts.put(token, new CheckoutAttempt(carId, null));
            model.addAttribute("checkoutToken", token);
        }
        model.addAttribute("car", car);
        return "checkout";
    }

    @PostMapping("/payments/card")
    public String payCard(@RequestParam String checkoutToken, @RequestParam int days,
                          @RequestParam PaymentMethod method, @RequestParam String demoCardToken,
                          HttpSession session) {
        synchronized (session) {
            CheckoutAttempt attempt = requireAttempt(session, checkoutToken);
            if (attempt.paymentId() != null) {
                return redirect(payments.findById(attempt.paymentId()));
            }
            Payment payment = payments.processCard(attempt.carId(), days, method, demoCardToken);
            attempts(session).put(checkoutToken, new CheckoutAttempt(attempt.carId(), payment.getId()));
            return redirect(payment);
        }
    }

    @PostMapping("/payments/pix")
    public String generatePix(@RequestParam String checkoutToken, @RequestParam int days,
                              HttpSession session) {
        synchronized (session) {
            CheckoutAttempt attempt = requireAttempt(session, checkoutToken);
            if (attempt.paymentId() != null) {
                return redirect(payments.findById(attempt.paymentId()));
            }
            Payment payment = payments.generatePix(attempt.carId(), days);
            attempts(session).put(checkoutToken, new CheckoutAttempt(attempt.carId(), payment.getId()));
            return redirect(payment);
        }
    }

    @GetMapping("/payments/{paymentId}/pix")
    public String pix(@PathVariable Long paymentId, HttpSession session, Model model) {
        Payment payment = ownedPayment(paymentId, session);
        if (payment.getMethod() != PaymentMethod.PIX || payment.getStatus() != PaymentStatus.PENDING) {
            return "redirect:/payments/" + paymentId + "/result";
        }
        addPayment(model, payment);
        return "pix-payment";
    }

    @PostMapping("/payments/{paymentId}/pix/confirm")
    public String confirmPix(@PathVariable Long paymentId, HttpSession session) {
        synchronized (session) {
            ownedPayment(paymentId, session);
            payments.confirmPix(paymentId);
            return "redirect:/payments/" + paymentId + "/result";
        }
    }

    @GetMapping("/payments/{paymentId}/result")
    public String result(@PathVariable Long paymentId, HttpSession session, Model model) {
        Payment payment = ownedPayment(paymentId, session);
        if (payment.getStatus() == PaymentStatus.PENDING) {
            return redirect(payment);
        }
        addPayment(model, payment);
        return "result";
    }

    private void addPayment(Model model, Payment payment) {
        model.addAttribute("payment", payment);
        model.addAttribute("car", cars.findById(payment.getCarId()));
        model.addAttribute("methodLabel", switch (payment.getMethod()) {
            case CREDIT_CARD -> "Cartão de crédito";
            case DEBIT_CARD -> "Cartão de débito";
            case PIX -> "Pix";
        });
    }

    private Payment ownedPayment(Long id, HttpSession session) {
        synchronized (session) {
            boolean owned = attempts(session).values().stream()
                    .anyMatch(attempt -> id.equals(attempt.paymentId()));
            if (!owned) {
                throw new NoSuchElementException("Pagamento não encontrado nesta sessão.");
            }
        }
        return payments.findById(id);
    }

    private CheckoutAttempt requireAttempt(HttpSession session, String token) {
        CheckoutAttempt attempt = attempts(session).get(token);
        if (attempt == null) {
            throw new IllegalArgumentException("Checkout expirado. Volte à coleção e tente novamente.");
        }
        return attempt;
    }

    @SuppressWarnings("unchecked")
    private Map<String, CheckoutAttempt> attempts(HttpSession session) {
        Map<String, CheckoutAttempt> result = (Map<String, CheckoutAttempt>) session.getAttribute(CHECKOUTS);
        if (result == null) {
            result = new LinkedHashMap<>();
            session.setAttribute(CHECKOUTS, result);
        }
        return result;
    }

    private String redirect(Payment payment) {
        String suffix = payment.getStatus() == PaymentStatus.PENDING ? "/pix" : "/result";
        return "redirect:/payments/" + payment.getId() + suffix;
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ModelAndView notFound(NoSuchElementException exception) {
        return error(exception.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ModelAndView conflict(IllegalStateException exception) {
        return error(exception.getMessage(), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ModelAndView invalid(IllegalArgumentException exception) {
        return error(exception.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public ModelAndView malformedRequest(Exception exception) {
        return error("Verifique os campos e tente novamente.", HttpStatus.BAD_REQUEST);
    }

    private ModelAndView error(String message, HttpStatus status) {
        ModelAndView view = new ModelAndView("result");
        view.addObject("errorMessage", message);
        view.setStatus(status);
        return view;
    }

    private record CheckoutAttempt(Long carId, Long paymentId) { }
}
