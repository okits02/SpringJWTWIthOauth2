package com.okits02.SpringJWTWithOauth2.model.dto;

import java.time.LocalDate;

import com.okits02.SpringJWTWithOauth2.validator.RegexConstraint;

import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Data;
import lombok.experimental.FieldDefaults;

/**
 * Thong tin ca nhan cua chinh nguoi dung. Dung cho CA HAI chieu:
 * request cua {@code PUT /users/me} va response cua {@code GET /users/me}.
 *
 * <p><b>Day la API partial update: {@code null} nghia la "khong doi".</b> Vi vay
 * KHONG field nao duoc {@code @NotBlank} - neu co thi nguoi dung buoc phai gui
 * lai toan bo thong tin moi lan sua mot field. Cac rang buoc duoi day deu cho
 * {@code null} di qua:
 *
 * <ul>
 *   <li>{@code @Size}, {@code @Email}, {@code @PastOrPresent} cua Jakarta: hop le khi null
 *   <li>{@code RegexValidator.isValid} tra {@code true} khi null
 * </ul>
 *
 * <p>Chuan hoa (trim, ha chu thuong) nam o {@code UsersMapper.updateMyInfo},
 * khong o day.
 *
 * <p><b>Canh bao chua xu ly:</b> doi {@code email} qua endpoint nay KHONG reset
 * {@code email_verified}, nen nguoi dung co the tro email da xac thuc sang dia
 * chi cua nguoi khac roi chiem duong reset mat khau cua ho. Xem muc A1 trong
 * {@code docs/van-de-ton-dong.md} - can {@code pending_email} truoc khi mo
 * endpoint nay ra cho nguoi dung thuc.
 */
@Data
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserInfoDTO {

    @RegexConstraint(min = 6, max = 50, message = "INVALID_USERNAME")
    String userName;

    @RegexConstraint(min = 9, max = 10, pattern = "^(03|05|07|08|09)\\d+$", message = "INVALID_PHONE")
    String phone;

    /** Cot DB la {@code VARCHAR(255)}; thieu chan o day thi loi thanh 409 "User already exists". */
    @Size(max = 255, message = "INVALID_NAME")
    String firstName;

    @Size(max = 255, message = "INVALID_NAME")
    String lastName;

    @PastOrPresent(message = "INVALID_DOB")
    LocalDate dob;
}
