package com.example.quanlybanhang.service.impl;

import com.example.quanlybanhang.common.AddressStatus;
import com.example.quanlybanhang.common.OrderPaymentStatus;
import com.example.quanlybanhang.constant.MessageConstants;
import com.example.quanlybanhang.constant.SalesManagementConstants;
import com.example.quanlybanhang.exeption.InvalidException;
import com.example.quanlybanhang.models.User;
import com.example.quanlybanhang.models.Address;
import com.example.quanlybanhang.models.OrderPayment;
import com.example.quanlybanhang.models.OrderPaymentHistory;
import com.example.quanlybanhang.service.AddressService;
import com.example.quanlybanhang.repository.OrderPaymentHistoryRepository;
import com.example.quanlybanhang.repository.OrderPaymentRepository;
import com.example.quanlybanhang.service.OrderPaymentService;
import com.example.quanlybanhang.service.ShoppingCartService;
import com.example.quanlybanhang.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.*;

@Service
@RequiredArgsConstructor
public class OrderPaymentServiceImpl implements OrderPaymentService {

    /**
     * Luồng trạng thái hợp lệ của đơn hàng:
     * ORDER_SUCCESSFUL -> ORDER_CONFIRM | ORDER_CANCELLED
     * ORDER_CONFIRM    -> DELIVERY_SUCCESSFUL | ORDER_CANCELLED
     * DELIVERY_SUCCESSFUL -> ORDER_RETURN
     * ORDER_CANCELLED, ORDER_RETURN: trạng thái cuối
     */
    private static final Map<OrderPaymentStatus, Set<OrderPaymentStatus>> ALLOWED_TRANSITIONS = Map.of(
            OrderPaymentStatus.ORDER_SUCCESSFUL,
            Set.of(OrderPaymentStatus.ORDER_CONFIRM, OrderPaymentStatus.ORDER_CANCELLED),
            OrderPaymentStatus.ORDER_CONFIRM,
            Set.of(OrderPaymentStatus.DELIVERY_SUCCESSFUL, OrderPaymentStatus.ORDER_CANCELLED),
            OrderPaymentStatus.DELIVERY_SUCCESSFUL,
            Set.of(OrderPaymentStatus.ORDER_RETURN)
    );

    private final UserService userService;
    private final ShoppingCartService shoppingCartService;
    private final AddressService addressService;
    private static final int NOTE_MAX_LENGTH = 500;

    private final OrderPaymentRepository orderPaymentRepository;
    private final OrderPaymentHistoryRepository orderPaymentHistoryRepository;

    private void validateOrderPayment(OrderPayment orderPayment) {
        if (orderPayment.getIdUser() == null) {
            throw new InvalidException("Không tìm thấy idUser");
        }
        if (orderPayment.getIdAddress() == null) {
            throw new InvalidException("Không tìm thấy idAddress");
        }
        if (orderPayment.getIdShoppingCart() == null) {
            throw new InvalidException("Không tìm thấy idShoppingCart");
        }
        if (orderPayment.getNote() != null && orderPayment.getNote().length() > NOTE_MAX_LENGTH) {
            throw new InvalidException("Ghi chú không quá " + NOTE_MAX_LENGTH + " kí tự");
        }
    }

    @Override
    @Transactional
    public OrderPayment createOrderPayment(OrderPayment orderPayment) {
        validateOrderPayment(orderPayment);
        userService.lockActiveUser(orderPayment.getIdUser());

        // Mỗi giỏ chỉ được tạo 1 đơn (kể cả đơn đã huỷ: giỏ đã được hoàn kho, tạo đơn mới sẽ làm lệch tồn kho)
        if (orderPaymentRepository.existsByIdShoppingCart(orderPayment.getIdShoppingCart())) {
            throw new InvalidException("Giỏ hàng này đã được tạo đơn");
        }

        // Địa chỉ giao hàng phải thuộc user và còn hiệu lực
        Address address = addressService.getDetailAddress(orderPayment.getIdAddress());
        if (!Objects.equals(address.getIdUser(), orderPayment.getIdUser())
                || AddressStatus.INACTIVE.equals(address.getStatus())) {
            throw new InvalidException("Không tìm thấy địa chỉ giao hàng");
        }

        // Thanh toán giỏ trong cùng transaction: kiểm tra giỏ thuộc user, còn hàng, trừ kho, chốt giá.
        // Tổng tiền lấy từ server, không tin giá trị client gửi lên.
        String totalOrderAmount = shoppingCartService
                .checkoutForOrder(orderPayment.getIdShoppingCart(), orderPayment.getIdUser());

        orderPayment.setTotalOrderAmount(totalOrderAmount);
        orderPayment.setId(null);
        orderPayment.setEstimatedOverdue(false);
        orderPayment.setOrderPaymentStatus(OrderPaymentStatus.ORDER_SUCCESSFUL);
        orderPayment.setCreatedAt(new Date());
        orderPayment.setDeliveryMethod("COD");

        Date today = new Date();
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(today);
        calendar.add(Calendar.DAY_OF_MONTH, 3);
        Date futureDate = calendar.getTime();

        orderPayment.setEstimatedDelivery(futureDate);
        OrderPayment orderPayment1;
        try {
            orderPayment1 = orderPaymentRepository.saveAndFlush(orderPayment);
        } catch (DataIntegrityViolationException e) {
            // 2 request tạo đơn cho cùng 1 giỏ đồng thời: ràng buộc unique id_shopping_cart chặn request sau
            // (exception làm rollback cả transaction, kể cả phần trừ kho)
            throw new InvalidException("Giỏ hàng này đã được tạo đơn");
        }
        OrderPaymentHistory orderPaymentHistory =
                initOrderPaymentHistory(orderPayment1.getOrderPaymentStatus(), orderPayment1.getId());
        orderPaymentHistoryRepository.save(orderPaymentHistory);
        return orderPayment1;
    }

    private OrderPaymentHistory initOrderPaymentHistory(OrderPaymentStatus orderPaymentStatus, Long idOrderPayment) {
        OrderPaymentHistory orderPaymentHistory = new OrderPaymentHistory();
        orderPaymentHistory.setIdOrderPayment(idOrderPayment);
        orderPaymentHistory.setStatus(orderPaymentStatus);
        orderPaymentHistory.setCreatedAt(new Date());
        return orderPaymentHistory;
    }

    @Override
    @Transactional
    public OrderPayment updateStatusOrderPayment(Long idOrderPayment, OrderPaymentStatus status, Long idUser) {
        if (Objects.isNull(status)) {
            throw new InvalidException("Trạng thái đơn hàng không hợp lệ");
        }
        // Khoá dòng đơn hàng: 2 request huỷ / trả cùng lúc sẽ chạy lần lượt, request sau thấy trạng thái mới
        OrderPayment orderPayment = orderPaymentRepository.findByIdForUpdate(idOrderPayment)
                .orElseThrow(() -> new InvalidException("Không tìm thấy Đơn hàng"));
        // Admin được đổi mọi trạng thái; người mua chỉ được huỷ / trả / xác nhận đã nhận đơn của chính mình
        User user = userService.checkExistUser(idUser);
        if (!SalesManagementConstants.ROLE_ADMIN.equals(user.getRole())) {
            if (!Objects.equals(orderPayment.getIdUser(), idUser)) {
                throw new InvalidException(MessageConstants.ORDER_IS_NOT_OF_USE);
            }
            if (!OrderPaymentStatus.ORDER_CANCELLED.equals(status)
                    && !OrderPaymentStatus.ORDER_RETURN.equals(status)
                    && !OrderPaymentStatus.DELIVERY_SUCCESSFUL.equals(status)) {
                throw new InvalidException(MessageConstants.NOT_ADMIN);
            }
        }
        OrderPaymentStatus currentStatus = orderPayment.getOrderPaymentStatus();
        if (!ALLOWED_TRANSITIONS.getOrDefault(currentStatus, Set.of()).contains(status)) {
            throw new InvalidException("Không thể chuyển đơn hàng từ trạng thái " + currentStatus + " sang " + status);
        }
        // Huỷ hoặc trả hàng thì hoàn lại tồn kho
        if (OrderPaymentStatus.ORDER_CANCELLED.equals(status) || OrderPaymentStatus.ORDER_RETURN.equals(status)) {
            shoppingCartService.restoreStock(orderPayment.getIdShoppingCart());
        }
        orderPayment.setOrderPaymentStatus(status);
        orderPayment.setUpdatedAt(new Date());
        OrderPaymentHistory orderPaymentHistory =
                initOrderPaymentHistory(status, orderPayment.getId());
        orderPaymentHistoryRepository.save(orderPaymentHistory);
        return orderPaymentRepository.save(orderPayment);
    }

    /**
     * Đơn hàng quá hạn khi thời điểm hiện tại đã vượt qua ngày giao dự kiến.
     */
    private boolean checkEstimatedOverdue(Date estimatedDeliveryDate) {
        if (Objects.isNull(estimatedDeliveryDate)) return false;
        return new Date().after(estimatedDeliveryDate);
    }

    @Override
    public OrderPayment getDetailOrderPayment(Long idOrderPayment) {
        Optional<OrderPayment> optionalOrderPayment = orderPaymentRepository.findById(idOrderPayment);
        if (optionalOrderPayment.isEmpty()) throw new InvalidException("Không tìm thấy Đơn hàng");
        OrderPayment orderPayment = optionalOrderPayment.get();
        if (refreshEstimatedOverdue(orderPayment)) {
            orderPaymentRepository.save(orderPayment);
        }
        return orderPayment;
    }

    /**
     * Đánh dấu quá hạn cho đơn chưa giao xong (vừa đặt hoặc đã xác nhận) mà đã qua ngày giao dự kiến.
     * Trả về true nếu có thay đổi (cần lưu).
     */
    private boolean refreshEstimatedOverdue(OrderPayment orderPayment) {
        boolean notDelivered = OrderPaymentStatus.ORDER_SUCCESSFUL.equals(orderPayment.getOrderPaymentStatus())
                || OrderPaymentStatus.ORDER_CONFIRM.equals(orderPayment.getOrderPaymentStatus());
        if (notDelivered
                && !orderPayment.isEstimatedOverdue()
                && checkEstimatedOverdue(orderPayment.getEstimatedDelivery())) {
            orderPayment.setEstimatedOverdue(true);
            return true;
        }
        return false;
    }

    private List<OrderPayment> refreshEstimatedOverdue(List<OrderPayment> orderPaymentList) {
        if (CollectionUtils.isEmpty(orderPaymentList)) return new ArrayList<>();
        List<OrderPayment> changed = orderPaymentList.stream().filter(this::refreshEstimatedOverdue).toList();
        if (!changed.isEmpty()) {
            orderPaymentRepository.saveAll(changed);
        }
        return orderPaymentList;
    }

    @Override
    public List<OrderPayment> getAllOrderPaymentByIdUserAndOrderPaymentStatus
            (Long idUser, OrderPaymentStatus orderPaymentStatus) {
        List<OrderPayment> orderPaymentList;
        if (Objects.isNull(orderPaymentStatus)) {
            orderPaymentList = orderPaymentRepository.getAllOrderPaymentByIdUser(idUser);
        } else {
            orderPaymentList = orderPaymentRepository.
                    getAllOrderPaymentByIdUserAndOrderPaymentStatus(idUser, orderPaymentStatus);
        }
        return refreshEstimatedOverdue(orderPaymentList);
    }

    @Override
    public List<OrderPayment> getAllOrderPaymentByOrderPaymentStatus(OrderPaymentStatus orderPaymentStatus) {
        List<OrderPayment> orderPaymentList = Objects.isNull(orderPaymentStatus)
                ? orderPaymentRepository.findAll()
                : orderPaymentRepository.getAllOrderPaymentByOrderPaymentStatus(orderPaymentStatus);
        return refreshEstimatedOverdue(orderPaymentList);
    }
}
