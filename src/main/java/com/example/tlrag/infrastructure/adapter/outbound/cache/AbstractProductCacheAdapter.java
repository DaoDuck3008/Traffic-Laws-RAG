package com.example.tlrag.infrastructure.adapter.outbound.cache;

import com.example.tlrag.application.pagination.PageQuery;
import com.example.tlrag.application.pagination.PageResult;
import com.example.tlrag.application.port.outbound.ProductRepositoryPort;
import com.example.tlrag.domain.model.Product;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Optional;
import java.util.UUID;

/**
 * Mục đích: đứng trước repository JPA/JDBC để cache kết quả findById.
 * Service chỉ thấy ProductRepositoryPort nên không biết có cache hay không.
 *
 * <ul>
 * <li>Đang trong transaction ghi thì đọc thẳng DB, để luôn sửa trên dữ liệu mới
 * nhất.</li>
 * <li>Xóa cache sau khi commit, để rollback không làm cache sai.</li>
 * <li>Request khác vẫn có thể đọc bản cũ ngay trước lúc commit rồi ghi vào
 * cache; TTL giới hạn việc này.</li>
 * </ul>
 */
public abstract class AbstractProductCacheAdapter implements ProductRepositoryPort {

    private final ProductRepositoryPort delegate;

    protected AbstractProductCacheAdapter(ProductRepositoryPort delegate) {
        this.delegate = delegate;
    }

    protected abstract Optional<Product> read(UUID id);

    protected abstract void write(Product product);

    protected abstract void evict(UUID id);

    @Override
    public Optional<Product> findById(UUID id) {
        if (inWriteTransaction()) {
            return delegate.findById(id);
        }
        Optional<Product> cached = read(id);
        if (cached.isPresent()) {
            return cached;
        }
        Optional<Product> found = delegate.findById(id);
        found.ifPresent(this::write);
        return found;
    }

    @Override
    public Product save(Product product) {
        Product saved = delegate.save(product);
        evictAfterCommit(saved.id());
        return saved;
    }

    /** Danh sách không cache: mỗi lần thêm hoặc sửa đều làm mọi trang cũ đi. */
    @Override
    public PageResult<Product> findAll(PageQuery query) {
        return delegate.findAll(query);
    }

    private void evictAfterCommit(UUID id) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            evict(id);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                evict(id);
            }
        });
    }

    private static boolean inWriteTransaction() {
        return TransactionSynchronizationManager.isActualTransactionActive()
                && !TransactionSynchronizationManager.isCurrentTransactionReadOnly();
    }
}
