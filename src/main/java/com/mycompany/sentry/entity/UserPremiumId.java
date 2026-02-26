package com.mycompany.sentry.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Objects;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserPremiumId implements Serializable {

    private Integer user;  // Phải khớp với tên field trong entity
    private Integer plan;  // Phải khớp với tên field trong entity

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserPremiumId that = (UserPremiumId) o;
        return Objects.equals(user, that.user) && Objects.equals(plan, that.plan);
    }

    @Override
    public int hashCode() {
        return Objects.hash(user, plan);
    }
}
