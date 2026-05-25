package com.example.B2_SS10_IT211.controller;

import com.example.B2_SS10_IT211.dto.OrderRequestDTO;
import com.example.B2_SS10_IT211.dto.PaymentRequestDTO;
import com.example.B2_SS10_IT211.dto.UserAccountDTO;
import com.example.B2_SS10_IT211.dto.UserDTO;
import com.example.B2_SS10_IT211.exception.BusinessException;
import com.example.B2_SS10_IT211.model.Order;
import com.example.B2_SS10_IT211.model.User;
import com.example.B2_SS10_IT211.model.UserAccount;
import com.example.B2_SS10_IT211.service.PaymentService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/users")
    public ResponseEntity<?> createUser(@Valid @RequestBody UserDTO userDTO, BindingResult bindingResult) {
        log.info("Nhận request POST tạo mới User. Dữ liệu: {}", userDTO);

        if (bindingResult.hasErrors()) {
            String errorMsg = bindingResult.getFieldErrors().stream()
                    .map(error -> String.format("%s: %s", error.getField(), error.getDefaultMessage()))
                    .collect(Collectors.joining(", "));
            log.warn("Yêu cầu tạo User bị từ chối do vi phạm Validation: {}", errorMsg);
            return ResponseEntity.badRequest().body(errorMsg);
        }

        try {
            User user = paymentService.createUser(userDTO);
            return ResponseEntity.status(HttpStatus.CREATED).body(user);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Lỗi hệ thống khi tạo User");
        }
    }

    @PostMapping("/accounts")
    public ResponseEntity<?> createAccount(@Valid @RequestBody UserAccountDTO accountDTO, BindingResult bindingResult) {
        log.info("Nhận request POST tạo tài khoản UserAccount. Dữ liệu: {}", accountDTO);

        if (bindingResult.hasErrors()) {
            String errorMsg = bindingResult.getFieldErrors().stream()
                    .map(error -> String.format("%s: %s", error.getField(), error.getDefaultMessage()))
                    .collect(Collectors.joining(", "));
            log.warn("Yêu cầu tạo tài khoản bị từ chối do vi phạm Validation: {}", errorMsg);
            return ResponseEntity.badRequest().body(errorMsg);
        }

        try {
            UserAccount account = paymentService.createAccount(accountDTO);
            return ResponseEntity.status(HttpStatus.CREATED).body(account);
        } catch (BusinessException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Lỗi hệ thống khi khởi tạo tài khoản");
        }
    }

    @PostMapping("/orders")
    public ResponseEntity<?> createOrder(@Valid @RequestBody OrderRequestDTO orderDTO, BindingResult bindingResult) {
        log.info("Nhận request POST tạo mới đơn hàng. Dữ liệu: {}", orderDTO);

        if (bindingResult.hasErrors()) {
            String errorMsg = bindingResult.getFieldErrors().stream()
                    .map(error -> String.format("%s: %s", error.getField(), error.getDefaultMessage()))
                    .collect(Collectors.joining(", "));
            log.warn("Yêu cầu tạo đơn hàng bị từ chối do vi phạm Validation: {}", errorMsg);
            return ResponseEntity.badRequest().body(errorMsg);
        }

        try {
            Order order = paymentService.createOrder(orderDTO);
            return ResponseEntity.status(HttpStatus.CREATED).body(order);
        } catch (BusinessException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Lỗi hệ thống khi tạo đơn hàng");
        }
    }

    @PostMapping("/payment/pay")
    public ResponseEntity<?> pay(@Valid @RequestBody PaymentRequestDTO paymentRequestDTO, BindingResult bindingResult) {
        log.info("Nhận request POST thanh toán đơn hàng. Dữ liệu: {}", paymentRequestDTO);

        if (bindingResult.hasErrors()) {
            String errorMsg = bindingResult.getFieldErrors().stream()
                    .map(error -> String.format("%s: %s", error.getField(), error.getDefaultMessage()))
                    .collect(Collectors.joining(", "));
            log.warn("Yêu cầu thanh toán bị từ chối do vi phạm Validation: {}", errorMsg);
            return ResponseEntity.badRequest().body(errorMsg);
        }

        try {
            paymentService.pay(paymentRequestDTO);
            Map<String, String> response = new HashMap<>();
            response.put("status", "SUCCESS");
            response.put("message", "Thanh toán thành công và cập nhật đơn hàng thành PAID!");
            return ResponseEntity.ok(response);
        } catch (BusinessException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Lỗi hệ thống khi xử lý thanh toán: " + e.getMessage());
        }
    }
}
