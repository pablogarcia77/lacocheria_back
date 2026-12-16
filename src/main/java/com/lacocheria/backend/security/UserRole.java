package com.lacocheria.backend.security;

public enum UserRole {
    ADMINISTRADOR,
    CONTADOR,
    VENDEDOR,
    COBRADOR;

    public String authority() {
        return "ROLE_" + name();
    }
}
