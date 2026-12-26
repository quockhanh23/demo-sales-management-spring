package com.example.quanlybanhang.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.util.Date;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@DynamicUpdate // chỉ ghi cột có thay đổi, để 2 thao tác cùng lúc (sửa hồ sơ, đổi mật khẩu, khoá) không đè lên nhau
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, length = 50)
    private String username;
    // WRITE_ONLY: vẫn nhận từ request (đăng ký, đăng nhập) nhưng không bao giờ trả ra JSON
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(length = 40)
    private String password;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(length = 40)
    private String confirmPassword;
    @Column(length = 100)
    private String fullName;
    private Date dateOfBirth;
    @Column(length = 20)
    private String phone;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Column(length = 20)
    private String pin;
    @Column(length = 20)
    private String status;
    @Column(length = 20)
    private String role;
    @Lob
    private String avatar;
    private Date createdAt;
    private Date updatedAt;
}
