package com.okits02.SpringJWTWithOauth2.projection;

import java.time.LocalDate;

/**
 * Interface projection cho native query trong {@code UserRepository}.
 *
 * <p>Phai la interface (khong phai record): Spring Data dung Tuple proxy cho
 * native query, class/record projection khong duoc ho tro on dinh.
 *
 * <p>{@code getRoles()} tra ve chuoi do {@code GROUP_CONCAT} sinh ra
 * (vi du {@code "USER,ADMIN"}), service chiu trach nhiem tach.
 */
public interface UserSummaryProjection {
    String getId();

    String getUserName();

    String getEmail();

    String getFirstName();

    String getLastName();

    String getPhone();

    LocalDate getDob();

    String getRoles();
}
