package com.example.quanlybanhang.service.impl;

import org.springframework.beans.BeanUtils;
import com.example.quanlybanhang.repository.UserRepository;
import com.example.quanlybanhang.dto.AdminOrderFilter;
import com.example.quanlybanhang.dto.AdminOrderDTO;
import com.example.quanlybanhang.common.CommonUtils;
import com.example.quanlybanhang.common.AddressStatus;
import com.example.quanlybanhang.common.OrderPaymentStatus;
import com.example.quanlybanhang.constant.MessageConstants;
import com.example.quanlybanhang.constant.SalesManagementConstants;
import com.example.quanlybanhang.exception.InvalidException;
import com.example.quanlybanhang.exception.OrderAlreadyExistsException;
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
import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderPaymentServiceImpl implements OrderPaymentService {

    /**
     * Luồng trạng thái hợp lệ của đơn hàng:
     * ORDER_SUCCESSFUL -> ORDER_CONFIRM | ORDER_CANCELLED
     * ORDER_CONFIRM    -> DELIVERY_SUCCESSFUL | ORDER_CANCELLED
     * DELIVERY_SUCCESSFUL -> ORDER_RETURN (chỉ admin; người mua gửi yêu cầu qua requestReturn)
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

    /** Tên trạng thái để báo cho người dùng, giống chữ hiển thị trên giao diện */
    private static final Map<OrderPaymentStatus, String> STATUS_LABELS = Map.of(
            OrderPaymentStatus.ORDER_SUCCESSFUL, "Đặt hàng thành công",
            OrderPaymentStatus.ORDER_CONFIRM, "Đang giao hàng",
            OrderPaymentStatus.DELIVERY_SUCCESSFUL, "Đã giao hàng",
            OrderPaymentStatus.ORDER_CANCELLED, "Đã hủy",
            OrderPaymentStatus.ORDER_RETURN, "Đã trả hàng"
    );

    private static final List<OrderPaymentStatus> NOT_DELIVERED_STATUSES =
            List.of(OrderPaymentStatus.ORDER_SUCCESSFUL, OrderPaymentStatus.ORDER_CONFIRM);

    private final UserService userService;
    private final ShoppingCartService shoppingCartService;
    private final AddressService addressService;
    private static final int NOTE_MAX_LENGTH = 500;

    private final OrderPaymentRepository orderPaymentRepository;
    private final OrderPaymentHistoryRepository orderPaymentHistoryRepository;
    private final UserRepository userRepository;

    /**
     * Đơn phải có user, địa chỉ, giỏ hàng và ghi chú không quá dài.
     */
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
            throw new OrderAlreadyExistsException();
        }

        // Địa chỉ giao hàng phải thuộc user và còn hiệu lực
        Address address = addressService.getDetailAddress(orderPayment.getIdAddress());
        if (!Objects.equals(address.getIdUser(), orderPayment.getIdUser())
                || AddressStatus.INACTIVE.equals(address.getStatus())) {
            throw new InvalidException("Không tìm thấy địa chỉ giao hàng");
        }

        // Thanh toán giỏ trong cùng transaction: kiểm tra giỏ thuộc user, còn hàng, trừ kho, chốt giá.
        // Tổng tiền lấy từ server; giá trị client gửi lên chỉ để biết khách đang thấy số tiền nào.
        String totalOrderAmount = shoppingCartService
                .checkoutForOrder(orderPayment.getIdShoppingCart(), orderPayment.getIdUser());

        // Khác nhau thì báo lỗi (rollback cả phần trừ kho) để khách xem lại trước khi đặt
        if (!isSameAmount(orderPayment.getTotalOrderAmount(), totalOrderAmount)) {
            throw new InvalidException("Giá hoặc số lượng sản phẩm vừa thay đổi, vui lòng kiểm tra lại tổng tiền rồi đặt hàng");
        }

        orderPayment.setTotalOrderAmount(totalOrderAmount);
        orderPayment.setId(null);
        orderPayment.setEstimatedOverdue(false);
        orderPayment.setReturnRequestedAt(null);
        orderPayment.setReturnRejectedAt(null);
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
            throw new OrderAlreadyExistsException();
        }
        OrderPaymentHistory orderPaymentHistory =
                initOrderPaymentHistory(orderPayment1.getOrderPaymentStatus(), orderPayment1.getId());
        orderPaymentHistoryRepository.save(orderPaymentHistory);
        return orderPayment1;
    }

    /**
     * Client không gửi tổng tiền thì bỏ qua bước so sánh.
     */
    private boolean isSameAmount(String clientAmount, String serverAmount) {
        if (StringUtils.isBlank(clientAmount)) return true;
        try {
            return new BigDecimal(clientAmount.trim()).compareTo(new BigDecimal(serverAmount)) == 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Tạo một dòng lịch sử đơn tại thời điểm hiện tại, chưa lưu vào DB.
     */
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
        OrderPayment orderPayment = lockOrder(idOrderPayment);
        // Admin được đổi mọi trạng thái; người mua chỉ được huỷ / xác nhận đã nhận đơn của chính mình
        User user = userService.checkExistUser(idUser);
        if (!SalesManagementConstants.ROLE_ADMIN.equals(user.getRole())) {
            if (!Objects.equals(orderPayment.getIdUser(), idUser)) {
                throw new InvalidException(MessageConstants.ORDER_IS_NOT_OF_USE);
            }
            if (OrderPaymentStatus.ORDER_RETURN.equals(status)) {
                throw new InvalidException("Trả hàng cần được cửa hàng duyệt, vui lòng gửi yêu cầu trả hàng");
            }
            if (!OrderPaymentStatus.ORDER_CANCELLED.equals(status)
                    && !OrderPaymentStatus.DELIVERY_SUCCESSFUL.equals(status)) {
                throw new InvalidException(MessageConstants.NOT_ADMIN);
            }
        }
        OrderPaymentStatus currentStatus = orderPayment.getOrderPaymentStatus();
        if (!ALLOWED_TRANSITIONS.getOrDefault(currentStatus, Set.of()).contains(status)) {
            throw new InvalidException("Không thể chuyển đơn hàng từ \"" + STATUS_LABELS.get(currentStatus)
                    + "\" sang \"" + STATUS_LABELS.get(status) + "\"");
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

    @Override
    @Transactional
    public OrderPayment requestReturn(Long idOrderPayment, Long idUser, String reason) {
        String validReason = validateReason(reason, "Bạn chưa nhập lý do trả hàng");
        // Khoá dòng: bấm đúp hoặc admin đang duyệt cùng lúc thì chạy lần lượt
        OrderPayment orderPayment = lockOrder(idOrderPayment);
        userService.checkExistUser(idUser);
        if (!Objects.equals(orderPayment.getIdUser(), idUser)) {
            throw new InvalidException(MessageConstants.ORDER_IS_NOT_OF_USE);
        }
        if (!OrderPaymentStatus.DELIVERY_SUCCESSFUL.equals(orderPayment.getOrderPaymentStatus())) {
            throw new InvalidException("Chỉ có thể yêu cầu trả đơn hàng đã giao");
        }
        if (Objects.nonNull(orderPayment.getReturnRequestedAt())) {
            throw new InvalidException("Đơn hàng này đang chờ duyệt trả hàng");
        }
        if (Objects.nonNull(orderPayment.getReturnRejectedAt())) {
            throw new InvalidException("Yêu cầu trả hàng của đơn này đã bị từ chối, không thể gửi lại");
        }
        Date now = new Date();
        orderPayment.setReturnRequestedAt(now);
        orderPayment.setUpdatedAt(now);
        saveReturnHistory(idOrderPayment, OrderPaymentHistory.EVENT_RETURN_REQUESTED, validReason);
        return orderPaymentRepository.save(orderPayment);
    }

    @Override
    @Transactional
    public OrderPayment rejectReturn(Long idOrderPayment, Long idAdmin, String reason) {
        String validReason = validateReason(reason, "Bạn chưa nhập lý do từ chối");
        OrderPayment orderPayment = lockOrder(idOrderPayment);
        userService.checkRoleAdmin(idAdmin);
        if (!OrderPaymentStatus.DELIVERY_SUCCESSFUL.equals(orderPayment.getOrderPaymentStatus())
                || Objects.isNull(orderPayment.getReturnRequestedAt())) {
            throw new InvalidException("Đơn hàng này không có yêu cầu trả hàng");
        }
        Date now = new Date();
        orderPayment.setReturnRequestedAt(null);
        orderPayment.setReturnRejectedAt(now);
        orderPayment.setUpdatedAt(now);
        saveReturnHistory(idOrderPayment, OrderPaymentHistory.EVENT_RETURN_REJECTED, validReason);
        return orderPaymentRepository.save(orderPayment);
    }

    /**
     * Kiểm tra lý do trả / từ chối trả hàng và bỏ dấu cách thừa; emptyMessage: thông báo khi để trống.
     */
    private String validateReason(String reason, String emptyMessage) {
        if (StringUtils.isBlank(reason)) {
            throw new InvalidException(emptyMessage);
        }
        String trimmed = reason.trim();
        if (trimmed.length() > NOTE_MAX_LENGTH) {
            throw new InvalidException("Lý do không quá " + NOTE_MAX_LENGTH + " kí tự");
        }
        return trimmed;
    }

    /** Yêu cầu / từ chối trả hàng không đổi trạng thái đơn nên ghi vào lịch sử bằng event */
    private void saveReturnHistory(Long idOrderPayment, String event, String reason) {
        OrderPaymentHistory history = initOrderPaymentHistory(null, idOrderPayment);
        history.setEvent(event);
        history.setNote(reason);
        orderPaymentHistoryRepository.save(history);
    }

    /**
     * Lấy đơn và khoá dòng (phải gọi trong transaction). Không tìm thấy thì báo lỗi.
     */
    private OrderPayment lockOrder(Long idOrderPayment) {
        return orderPaymentRepository.findByIdForUpdate(idOrderPayment)
                .orElseThrow(() -> new InvalidException("Không tìm thấy Đơn hàng"));
    }

    /**
     * Đơn hàng quá hạn khi đã hết ngày giao dự kiến (giao diện chỉ hiện ngày nên không xét giờ phút).
     */
    private boolean checkEstimatedOverdue(Date estimatedDeliveryDate) {
        if (Objects.isNull(estimatedDeliveryDate)) return false;
        ZoneId zone = ZoneId.systemDefault();
        // Ngày đọc từ DB là java.sql.Timestamp, đổi qua millis để dùng được với mọi kiểu Date
        LocalDate estimatedDay = new Date(estimatedDeliveryDate.getTime()).toInstant().atZone(zone).toLocalDate();
        return LocalDate.now(zone).isAfter(estimatedDay);
    }

    @Override
    public OrderPayment getDetailOrderPayment(Long idOrderPayment) {
        Optional<OrderPayment> optionalOrderPayment = orderPaymentRepository.findById(idOrderPayment);
        if (optionalOrderPayment.isEmpty()) throw new InvalidException("Không tìm thấy Đơn hàng");
        refreshEstimatedOverdue(List.of(optionalOrderPayment.get()));
        return optionalOrderPayment.get();
    }

    /**
     * Đơn chưa giao xong (vừa đặt hoặc đã xác nhận), chưa đánh dấu và đã qua ngày giao dự kiến.
     */
    private boolean isNewlyOverdue(OrderPayment orderPayment) {
        return NOT_DELIVERED_STATUSES.contains(orderPayment.getOrderPaymentStatus())
                && !orderPayment.isEstimatedOverdue()
                && checkEstimatedOverdue(orderPayment.getEstimatedDelivery());
    }

    /** Cập nhật cờ quá hạn trong DB và ngay trên các đơn được truyền vào */
    private void refreshEstimatedOverdue(List<OrderPayment> orderPaymentList) {
        List<OrderPayment> overdue = orderPaymentList.stream().filter(this::isNewlyOverdue).toList();
        if (!overdue.isEmpty()) {
            orderPaymentRepository.markEstimatedOverdue(
                    overdue.stream().map(OrderPayment::getId).toList(), NOT_DELIVERED_STATUSES);
            // Gán sau khi cập nhật DB: lúc này entity đã tách khỏi session, chỉ dùng để trả về
            overdue.forEach(item -> item.setEstimatedOverdue(true));
        }
    }

    @Override
    public Page<OrderPayment> getAllOrderPaymentByIdUserAndOrderPaymentStatus
            (Long idUser, OrderPaymentStatus orderPaymentStatus, Pageable pageable) {
        Page<OrderPayment> orderPaymentPage = Objects.isNull(orderPaymentStatus)
                ? orderPaymentRepository.getAllOrderPaymentByIdUserOrderByIdDesc(idUser, pageable)
                : orderPaymentRepository.getAllOrderPaymentByIdUserAndOrderPaymentStatusOrderByIdDesc
                (idUser, orderPaymentStatus, pageable);
        refreshEstimatedOverdue(orderPaymentPage.getContent());
        return orderPaymentPage;
    }

    @Override
    public Page<AdminOrderDTO> searchForAdmin(AdminOrderFilter filter, Pageable pageable) {
        LocalDate today = LocalDate.now();
        LocalDate from = filter.getFromDate();
        LocalDate to = filter.getToDate();
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidException("Từ ngày không được sau đến ngày");
        }
        // Không có đơn ở tương lai: đến ngày từ hôm nay trở đi thì khỏi lọc
        Date before = to == null || !to.isBefore(today) ? null : CommonUtils.startOfDay(to.plusDays(1));
        OrderPaymentStatus status = filter.isReturnRequested()
                ? OrderPaymentStatus.DELIVERY_SUCCESSFUL : filter.getOrderPaymentStatus();
        Page<OrderPayment> orderPage = orderPaymentRepository.searchForAdmin(status, filter.getIdCustomer(),
                filter.isReturnRequested(), filter.isOverdue() ? CommonUtils.startOfDay(today) : null,
                NOT_DELIVERED_STATUSES, from == null ? null : CommonUtils.startOfDay(from), before,
                StringUtils.trimToEmpty(filter.getKeyword()), CommonUtils.toLikeKeyword(filter.getKeyword()), pageable);
        refreshEstimatedOverdue(orderPage.getContent());
        Map<Long, User> customers = userRepository
                .findAllById(orderPage.stream().map(OrderPayment::getIdUser).distinct().toList())
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
        return orderPage.map(order -> toAdminOrder(order, customers.get(order.getIdUser())));
    }

    /**
     * Đổi đơn hàng sang DTO cho admin; customer null (không tìm thấy người đặt) thì để trống tên.
     */
    private AdminOrderDTO toAdminOrder(OrderPayment order, User customer) {
        AdminOrderDTO dto = new AdminOrderDTO();
        BeanUtils.copyProperties(order, dto);
        if (customer != null) {
            dto.setCustomerName(customer.getFullName());
            dto.setCustomerUsername(customer.getUsername());
        }
        return dto;
    }
}
