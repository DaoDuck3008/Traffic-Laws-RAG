package com.example.tlrag.infrastructure.adapter.inbound.web.filter;

import com.example.tlrag.application.context.RequestContext;
import com.example.tlrag.application.context.RequestContextHolder;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Mục đích: lấy thông tin người gọi (user, workspace) từ JWT đưa vào
 * RequestContext,
 * để tầng application dùng được mà không phụ thuộc Spring Security hay HTTP.
 *
 * <ul>
 * <li>Request chưa xác thực thì RequestContext để trống.</li>
 * <li>Luôn xóa context khi xong, tránh dữ liệu dính sang request khác.</li>
 * </ul>
 *
 * Thứ tự: nằm trong security filter chain, sau bước xác thực JWT (đăng ký ở
 * SecurityConfig).
 * Cố ý không là @Component để không bị servlet container đăng ký thêm lần nữa.
 */
public class RequestContextFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token) {
            RequestContextHolder.set(new RequestContext(
                    MDC.get(RequestIdFilter.MDC_KEY),
                    token.getToken().getSubject(),
                    token.getToken().getClaimAsString("workspace_id")));
        }
        try {
            chain.doFilter(request, response);
        } finally {
            RequestContextHolder.clear();
        }
    }
}
