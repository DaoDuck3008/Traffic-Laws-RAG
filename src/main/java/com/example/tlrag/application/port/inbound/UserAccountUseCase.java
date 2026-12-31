package com.example.tlrag.application.port.inbound;

public interface UserAccountUseCase {

    /** Tạo tài khoản, trả về false nếu đã có và chỉ đổi mật khẩu (kèm hủy các phiên đang mở). */
    boolean createOrResetPassword(String username, String password);
}
