package com.example.B2_SS10_IT211.service;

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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
public class PaymentService {

    private final UserRepository userRepository;
    private final UserAccountRepository userAccountRepository;
    private final OrderRepository orderRepository;

    public PaymentService(UserRepository userRepository,
                          UserAccountRepository userAccountRepository,
                          OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.userAccountRepository = userAccountRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public User createUser(UserDTO dto) {
        log.info("Bắt đầu khởi tạo User mới với username: {}, email: {}", dto.getUsername(), dto.getEmail());
        try {
            User user = new User();
            user.setUsername(dto.getUsername());
            user.setEmail(dto.getEmail());
            User savedUser = userRepository.save(user);
            log.info("Khởi tạo User thành công! ID: {}", savedUser.getId());
            return savedUser;
        } catch (Exception e) {
            log.error("Lỗi hệ thống khi tạo User: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Transactional
    public UserAccount createAccount(UserAccountDTO dto) {
        log.info("Bắt đầu khởi tạo UserAccount cho User ID: {} với số dư ban đầu: {}", dto.getUserId(), dto.getBalance());
        try {
            User user = userRepository.findById(dto.getUserId())
                    .orElseThrow(() -> {
                        String msg = "Không tìm thấy User với ID: " + dto.getUserId();
                        log.warn("Lỗi nghiệp vụ (WARN): {}", msg);
                        return new BusinessException(msg);
                    });

            if (userAccountRepository.findByUserId(dto.getUserId()).isPresent()) {
                String msg = "User với ID: " + dto.getUserId() + " đã có tài khoản thanh toán!";
                log.warn("Lỗi nghiệp vụ (WARN): {}", msg);
                throw new BusinessException(msg);
            }

            UserAccount account = new UserAccount();
            account.setUser(user);
            account.setBalance(dto.getBalance());
            UserAccount savedAccount = userAccountRepository.save(account);
            log.info("Khởi tạo UserAccount thành công cho User ID: {}! Account ID: {}, Số dư: {}",
                    dto.getUserId(), savedAccount.getId(), savedAccount.getBalance());
            return savedAccount;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Lỗi hệ thống khi khởi tạo UserAccount cho User ID: {}: {}", dto.getUserId(), e.getMessage(), e);
            throw e;
        }
    }

    @Transactional
    public Order createOrder(OrderRequestDTO dto) {
        log.info("Bắt đầu tạo Order mới cho User ID: {} với tổng tiền: {}", dto.getUserId(), dto.getTotalAmount());
        try {
            User user = userRepository.findById(dto.getUserId())
                    .orElseThrow(() -> {
                        String msg = "Không tìm thấy User với ID: " + dto.getUserId();
                        log.warn("Lỗi nghiệp vụ (WARN): {}", msg);
                        return new BusinessException(msg);
                    });

            Order order = new Order();
            order.setUser(user);
            order.setTotalAmount(dto.getTotalAmount());
            order.setStatus("PENDING");
            Order savedOrder = orderRepository.save(order);
            log.info("Tạo Order thành công! Order ID: {}, Trạng thái: PENDING", savedOrder.getId());
            return savedOrder;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Lỗi hệ thống khi tạo Order cho User ID: {}: {}", dto.getUserId(), e.getMessage(), e);
            throw e;
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void pay(PaymentRequestDTO dto) {
        Long orderId = dto.getOrderId();
        Long userId = dto.getUserId();
        Double amount = dto.getAmount();

        log.info("Bắt đầu xử lý giao dịch thanh toán. Order ID: {}, User ID: {}, Số tiền thanh toán: {}",
                orderId, userId, amount);

        try {
            if (amount != null && Math.abs(amount - 9999.0) < 0.001) {
                throw new RuntimeException("Đứt kết nối DB");
            }

            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new BusinessException("Không tìm thấy người dùng với ID: " + userId));

            Order order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new BusinessException("Không tìm thấy đơn đặt hàng với ID: " + orderId));

            if (!order.getUser().getId().equals(userId)) {
                throw new BusinessException("Đơn hàng với ID " + orderId + " không thuộc sở hữu của User với ID " + userId);
            }
            if ("PAID".equalsIgnoreCase(order.getStatus())) {
                throw new BusinessException("Đơn hàng với ID " + orderId + " đã ở trạng thái PAID (được thanh toán trước đó)!");
            }

            UserAccount account = userAccountRepository.findByUserId(userId)
                    .orElseThrow(() -> new BusinessException("Người dùng với ID " + userId + " chưa khởi tạo tài khoản thanh toán!"));

            if (!amount.equals(order.getTotalAmount())) {
                throw new BusinessException("Số tiền thanh toán (" + amount + ") không khớp với tổng tiền đơn hàng (" + order.getTotalAmount() + ")!");
            }

            if (account.getBalance() < order.getTotalAmount()) {
                throw new BusinessException("Tài khoản của User ID " + userId + " không đủ số dư để thanh toán đơn hàng ID " + orderId +
                        " (Số dư hiện tại: " + account.getBalance() + ", Tổng tiền cần trả: " + order.getTotalAmount() + ")");
            }

            double oldBalance = account.getBalance();
            double newBalance = oldBalance - amount;
            account.setBalance(newBalance);
            userAccountRepository.save(account);

            order.setStatus("PAID");
            orderRepository.save(order);

            log.info("Thanh toán thành công! [SUCCESS] Đơn hàng ID: {} đã chuyển sang PAID. User ID: {} bị trừ {} (Số dư cũ: {}, Số dư mới: {}).",
                    orderId, userId, amount, oldBalance, newBalance);

        } catch (BusinessException e) {
            log.warn("Lỗi nghiệp vụ thanh toán (WARN): {}", e.getMessage());
            throw e;
        } catch (RuntimeException e) {
            log.error("Lỗi hệ thống nghiêm trọng khi xử lý thanh toán đơn hàng ID: {} (ERROR): {}", orderId, e.getMessage(), e);
            throw e;
        }
    }
}
