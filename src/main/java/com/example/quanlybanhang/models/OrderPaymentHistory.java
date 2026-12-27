package com.example.quanlybanhang.models;

import com.example.quanlybanhang.common.OrderPaymentStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(indexes = @Index(columnList = "idOrderPayment"))
public class OrderPaymentHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long idOrderPayment;
    @Column(length = 20)
    private OrderPaymentStatus status;
    private Date createdAt;
    public static final String EVENT_RETURN_REQUESTED = "RETURN_REQUESTED";
    public static final String EVENT_RETURN_REJECTED = "RETURN_REJECTED";
    /** Việc không làm đổi trạng thái đơn (EVENT_...); khi đó status để null */
    @Column(length = 30)
    private String event;
    /** Lý do yêu cầu / từ chối trả hàng */
    @Column(length = 500)
    private String note;
}
