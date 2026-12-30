package com.example.tlrag.infrastructure.adapter.inbound.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Mục đích: ghi một dòng log cho mỗi request, gồm method, path, status và thời
 * gian xử lý.
 *
 * <ul>
 * <li>Không log header, query string hay body, để tránh lộ token và dữ liệu cá
 * nhân.</li>
 * <li>Bỏ qua /actuator, vì health check gọi liên tục sẽ làm rối log.</li>
 * </ul>
 *
 * Thứ tự: ngay sau RequestIdFilter và trước security, nên request bị 401/403
 * cũng được ghi lại.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class AccessLogFilter extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            log.info("{} {} -> {} ({} ms)", request.getMethod(), request.getRequestURI(),
                    response.getStatus(), (System.nanoTime() - start) / 1_000_000);
        }
    }
}
