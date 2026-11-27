package com.tricore.crmtoyota.domain.enums;

import com.tricore.crmtoyota.domain.entity.Customer;

public enum CustomerType {
    NATURAL, EMPRESA;
    public boolean matches(Customer customer) {
        boolean company = customer.getDocumentType() == DocumentType.RUC && customer.getDocumentNumber().startsWith("20");
        return this == EMPRESA ? company : !company;
    }
}
