package vn.pam.core.app.fleet.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "operators")
@Getter
@Setter
public class Operator {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private String name;

    private String hotline;

    private String logoUrl;

    private Boolean isActive = Boolean.TRUE;

    private String bannerUrl;

    private String description;

    /** Trung bình sao của reviews thuộc nhà xe (1 chữ số); null = chưa có đánh giá. Chỉ hệ thống cập nhật (PYC-01 §3.6). */
    private BigDecimal rating;

    private Integer reviewCount = 0;
}
