package com.mycompany.sentry.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "UserToken")
@Data
public class UserToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "AccessTokenID")
    private Integer accessTokenID;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "UserID", nullable = false)
    private User user;

    @Column(name = "Token", columnDefinition = "TEXT", nullable = false)
    private String token;

    @Column(name = "RefreshID", length = 255)
    private String refreshID;

    @Column(name = "DeviceID", length = 255)
    private String deviceID;

    @Column(name = "IPAddress", length = 50)
    private String ipAddress;

    @Column(name = "ExpiresAt")
    private LocalDateTime expiresAt;

    @Column(name = "IsRevoked")
    private Boolean isRevoked = false;
}
