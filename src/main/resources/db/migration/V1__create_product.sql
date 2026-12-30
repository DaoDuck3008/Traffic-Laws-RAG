CREATE TABLE product (
    id         BINARY(16)     NOT NULL,
    sku        VARCHAR(64)    NOT NULL,
    name       VARCHAR(255)   NOT NULL,
    price      DECIMAL(19, 2) NOT NULL,
    version    BIGINT         NOT NULL,
    created_at TIMESTAMP(6)   NOT NULL,
    updated_at TIMESTAMP(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_product_sku UNIQUE (sku)
);
