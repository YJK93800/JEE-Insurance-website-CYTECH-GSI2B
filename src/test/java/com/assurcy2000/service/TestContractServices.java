package com.assurcy2000.service;

import com.assurcy2000.dao.ContractDao;
import com.assurcy2000.dao.GuaranteeDao;
import com.assurcy2000.dao.InsuranceTypeDao;
import com.assurcy2000.dao.PaymentDao;
import com.assurcy2000.dao.UserDao;
import com.assurcy2000.persistence.TransactionRunner;

/** ContractService pour les tests qui n'utilisent que les contrats (lecture, suspension : pas d'échéancier). */
final class TestContractServices {

    private TestContractServices() {}

    static ContractService withContracts(ContractDao contractDao, TransactionRunner tx) {
        return new ContractService(contractDao, new UserDao(), new InsuranceTypeDao(), new GuaranteeDao(),
                new PaymentSchedule(new PaymentDao()), tx);
    }
}
