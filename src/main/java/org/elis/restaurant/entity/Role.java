package org.elis.restaurant.entity;

/**
 * Ruoli applicativi. Nel DB viene salvato il nome (ADMIN, STAFF, CUSTOMER);
 * Spring Security riceve l'authority con il prefisso "ROLE_".
 */
public enum Role {
    ADMIN,
    STAFF,
    CUSTOMER;

    public String authority() {
        return "ROLE_" + name();
    }
}
