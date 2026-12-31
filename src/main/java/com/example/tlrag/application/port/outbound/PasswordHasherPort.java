package com.example.tlrag.application.port.outbound;

public interface PasswordHasherPort {

    String hash(String password);

    /** hash null (không có tài khoản) thì vẫn tính toán như thật rồi trả về false. */
    boolean matches(String password, String hash);
}
