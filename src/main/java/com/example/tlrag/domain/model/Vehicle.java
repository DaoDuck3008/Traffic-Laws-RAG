package com.example.tlrag.domain.model;

import java.util.Arrays;
import java.util.Collection;
import java.util.Optional;

/** Đối tượng áp dụng đã có dữ liệu. Tên trùng với giá trị trong cột subjects. */
public enum Vehicle {

    O_TO("Ô tô"),
    XE_MAY("Xe máy");

    private final String label;

    Vehicle(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Optional<Vehicle> of(String name) {
        return Arrays.stream(values()).filter(vehicle -> vehicle.name().equals(name)).findFirst();
    }

    public static Optional<Vehicle> in(Collection<String> subjects) {
        return Arrays.stream(values()).filter(vehicle -> subjects.contains(vehicle.name())).findFirst();
    }
}
