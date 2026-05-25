package com.example.B2_SS10_IT211;

import com.example.B2_SS10_IT211.dto.OrderRequestDTO;
import com.example.B2_SS10_IT211.dto.PaymentRequestDTO;
import com.example.B2_SS10_IT211.dto.UserAccountDTO;
import com.example.B2_SS10_IT211.dto.UserDTO;
import com.example.B2_SS10_IT211.exception.BusinessException;
import com.example.B2_SS10_IT211.model.Order;
import com.example.B2_SS10_IT211.model.User;
import com.example.B2_SS10_IT211.model.UserAccount;
import com.example.B2_SS10_IT211.repository.OrderRepository;
import com.example.B2_SS10_IT211.repository.UserAccountRepository;
import com.example.B2_SS10_IT211.repository.UserRepository;
import com.example.B2_SS10_IT211.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class Session10Ex2ApplicationTests {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private OrderRepository orderRepository;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        userAccountRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void contextLoads() {
        assertNotNull(paymentService);
    }

    @Test
    void testCreateUserAndAccountSuccess() {
        UserDTO userDTO = new UserDTO();
        userDTO.setUsername("testuser");
        userDTO.setEmail("testuser@rikkei.com");
        User user = paymentService.createUser(userDTO);

        assertNotNull(user.getId());
        assertEquals("testuser", user.getUsername());

        UserAccountDTO accountDTO = new UserAccountDTO();
        accountDTO.setUserId(user.getId());
        accountDTO.setBalance(50000.0);
        UserAccount account = paymentService.createAccount(accountDTO);

        assertNotNull(account.getId());
        assertEquals(user.getId(), account.getUser().getId());
        assertEquals(50000.0, account.getBalance());
    }

    @Test
    void testCreateOrderSuccess() {
        UserDTO userDTO = new UserDTO();
        userDTO.setUsername("orderuser");
        userDTO.setEmail("orderuser@rikkei.com");
        User user = paymentService.createUser(userDTO);

        OrderRequestDTO orderRequest = new OrderRequestDTO();
        orderRequest.setUserId(user.getId());
        orderRequest.setTotalAmount(150000.0);
        Order order = paymentService.createOrder(orderRequest);

        assertNotNull(order.getId());
        assertEquals(user.getId(), order.getUser().getId());
        assertEquals(150000.0, order.getTotalAmount());
        assertEquals("PENDING", order.getStatus());
    }

    @Test
    void testPaymentSuccess() {
        // Create user, account with balance 200000, and order with totalAmount 120000
        UserDTO userDTO = new UserDTO();
        userDTO.setUsername("payuser");
        userDTO.setEmail("payuser@rikkei.com");
        User user = paymentService.createUser(userDTO);

        UserAccountDTO accountDTO = new UserAccountDTO();
        accountDTO.setUserId(user.getId());
        accountDTO.setBalance(200000.0);
        UserAccount account = paymentService.createAccount(accountDTO);

        OrderRequestDTO orderRequest = new OrderRequestDTO();
        orderRequest.setUserId(user.getId());
        orderRequest.setTotalAmount(120000.0);
        Order order = paymentService.createOrder(orderRequest);

        // Perform Payment
        PaymentRequestDTO paymentRequest = new PaymentRequestDTO();
        paymentRequest.setOrderId(order.getId());
        paymentRequest.setUserId(user.getId());
        paymentRequest.setAmount(120000.0);

        paymentService.pay(paymentRequest);

        // Verify balance deducted
        UserAccount updatedAccount = userAccountRepository.findById(account.getId()).orElseThrow();
        assertEquals(80000.0, updatedAccount.getBalance());

        // Verify order status updated to PAID
        Order updatedOrder = orderRepository.findById(order.getId()).orElseThrow();
        assertEquals("PAID", updatedOrder.getStatus());
    }

    @Test
    void testPaymentOrderNotBelongToUser() {
        // User 1
        UserDTO userDTO1 = new UserDTO();
        userDTO1.setUsername("u1");
        userDTO1.setEmail("u1@rikkei.com");
        User user1 = paymentService.createUser(userDTO1);

        UserAccountDTO accountDTO1 = new UserAccountDTO();
        accountDTO1.setUserId(user1.getId());
        accountDTO1.setBalance(100000.0);
        paymentService.createAccount(accountDTO1);

        // User 2
        UserDTO userDTO2 = new UserDTO();
        userDTO2.setUsername("u2");
        userDTO2.setEmail("u2@rikkei.com");
        User user2 = paymentService.createUser(userDTO2);

        // Order for User 1
        OrderRequestDTO orderRequest = new OrderRequestDTO();
        orderRequest.setUserId(user1.getId());
        orderRequest.setTotalAmount(50000.0);
        Order order = paymentService.createOrder(orderRequest);

        // Attempt to pay Order belonging to User 1 by User 2
        PaymentRequestDTO paymentRequest = new PaymentRequestDTO();
        paymentRequest.setOrderId(order.getId());
        paymentRequest.setUserId(user2.getId()); // Wrong user
        paymentRequest.setAmount(50000.0);

        BusinessException exception = assertThrows(BusinessException.class, () -> {
            paymentService.pay(paymentRequest);
        });

        assertTrue(exception.getMessage().contains("không thuộc sở hữu của User"));
    }

    @Test
    void testPaymentInsufficientBalance() {
        UserDTO userDTO = new UserDTO();
        userDTO.setUsername("pooruser");
        userDTO.setEmail("pooruser@rikkei.com");
        User user = paymentService.createUser(userDTO);

        UserAccountDTO accountDTO = new UserAccountDTO();
        accountDTO.setUserId(user.getId());
        accountDTO.setBalance(20000.0); // Only 20k
        paymentService.createAccount(accountDTO);

        OrderRequestDTO orderRequest = new OrderRequestDTO();
        orderRequest.setUserId(user.getId());
        orderRequest.setTotalAmount(50000.0); // Needs 50k
        Order order = paymentService.createOrder(orderRequest);

        PaymentRequestDTO paymentRequest = new PaymentRequestDTO();
        paymentRequest.setOrderId(order.getId());
        paymentRequest.setUserId(user.getId());
        paymentRequest.setAmount(50000.0);

        BusinessException exception = assertThrows(BusinessException.class, () -> {
            paymentService.pay(paymentRequest);
        });

        assertTrue(exception.getMessage().contains("không đủ số dư"));
    }

    @Test
    void testPaymentAlreadyPaid() {
        UserDTO userDTO = new UserDTO();
        userDTO.setUsername("paiduser");
        userDTO.setEmail("paiduser@rikkei.com");
        User user = paymentService.createUser(userDTO);

        UserAccountDTO accountDTO = new UserAccountDTO();
        accountDTO.setUserId(user.getId());
        accountDTO.setBalance(200000.0);
        paymentService.createAccount(accountDTO);

        OrderRequestDTO orderRequest = new OrderRequestDTO();
        orderRequest.setUserId(user.getId());
        orderRequest.setTotalAmount(80000.0);
        Order order = paymentService.createOrder(orderRequest);

        PaymentRequestDTO paymentRequest = new PaymentRequestDTO();
        paymentRequest.setOrderId(order.getId());
        paymentRequest.setUserId(user.getId());
        paymentRequest.setAmount(80000.0);

        paymentService.pay(paymentRequest); // First payment: SUCCESS

        // Second payment: Should fail
        BusinessException exception = assertThrows(BusinessException.class, () -> {
            paymentService.pay(paymentRequest);
        });

        assertTrue(exception.getMessage().contains("đã ở trạng thái PAID"));
    }

    @Test
    void testPaymentTransactionRollbackOnSevereFailure() {
        UserDTO userDTO = new UserDTO();
        userDTO.setUsername("rollbackuser");
        userDTO.setEmail("rollbackuser@rikkei.com");
        User user = paymentService.createUser(userDTO);

        UserAccountDTO accountDTO = new UserAccountDTO();
        accountDTO.setUserId(user.getId());
        accountDTO.setBalance(150000.0);
        UserAccount account = paymentService.createAccount(accountDTO);

        OrderRequestDTO orderRequest = new OrderRequestDTO();
        orderRequest.setUserId(user.getId());
        orderRequest.setTotalAmount(9999.0); // Total matches simulated failure value
        Order order = paymentService.createOrder(orderRequest);

        PaymentRequestDTO paymentRequest = new PaymentRequestDTO();
        paymentRequest.setOrderId(order.getId());
        paymentRequest.setUserId(user.getId());
        paymentRequest.setAmount(9999.0); // Triggers "Đứt kết nối DB"

        // Attempting payment: should throw RuntimeException
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            paymentService.pay(paymentRequest);
        });

        assertEquals("Đứt kết nối DB", exception.getMessage());

        // Verify Rollback: Account balance should remain 150000.0, order status should remain PENDING
        UserAccount rolledBackAccount = userAccountRepository.findById(account.getId()).orElseThrow();
        assertEquals(150000.0, rolledBackAccount.getBalance());

        Order rolledBackOrder = orderRepository.findById(order.getId()).orElseThrow();
        assertEquals("PENDING", rolledBackOrder.getStatus());
    }
}
