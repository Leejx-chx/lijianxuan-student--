package com.scm.contract.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scm.common.auth.CurrentUser;
import com.scm.contract.dto.ContractCreateRequest;
import com.scm.contract.dto.ContractQueryRequest;
import com.scm.contract.dto.ContractUpdateRequest;
import com.scm.contract.entity.Contract;

/**
 * 合同服务。
 */
public interface ContractService extends IService<Contract> {

    Contract createContract(ContractCreateRequest request);

    Contract updateContract(Long id, ContractUpdateRequest request);

    boolean deleteContract(Long id);

    IPage<Contract> pageContracts(long current, long size, ContractQueryRequest query, CurrentUser currentUser);

    Contract getContractById(Long id, CurrentUser currentUser);
}
