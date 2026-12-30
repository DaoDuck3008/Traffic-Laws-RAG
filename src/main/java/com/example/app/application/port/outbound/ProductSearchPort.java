package com.example.app.application.port.outbound;

import com.example.app.application.pagination.PageQuery;
import com.example.app.application.pagination.PageResult;
import com.example.app.domain.model.Product;

/** Mẫu: chưa service nào gọi. Tiêm vào service khi cần tìm kiếm. */
public interface ProductSearchPort {

    /** Thêm mới hoặc thay thế. Bản cũ hơn bản đang có thì bị bỏ qua. */
    void index(Product product);

    PageResult<Product> search(String keyword, PageQuery query);
}
