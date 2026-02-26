package com.mycompany.sentry.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequest {
    
    @NotBlank(message = "Họ và tên không được để trống")
    @Size(min = 2, max = 100, message = "Họ và tên phải từ 2 đến 100 ký tự")
    private String fullName;
    
    @Pattern(regexp = "^$|^[0-9]{10}$", message = "Số điện thoại phải có 10 chữ số")
    private String phoneNumber;
    
    @Pattern(regexp = "^$|^(Male|Female|Other)$", message = "Giới tính không hợp lệ")
    private String gender;
    
    @Pattern(regexp = "^$|^(Newbie|N5|N4|N3|N2|N1)$", message = "Trình độ tiếng Nhật không hợp lệ")
    private String japaneseLevel;
}
