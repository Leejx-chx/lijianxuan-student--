package com.scm.contract.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scm.contract.dto.ContractFulfillmentRecordCreateRequest;
import com.scm.contract.dto.ContractFulfillmentRecordUpdateRequest;
import com.scm.contract.entity.ContractFulfillmentRecord;

public interface ContractFulfillmentRecordService extends IService<ContractFulfillmentRecord> {

    ContractFulfillmentRecord createFulfillmentRecord(ContractFulfillmentRecordCreateRequest request);

    ContractFulfillmentRecord updateFulfillmentRecord(Long id, ContractFulfillmentRecordUpdateRequest request);

    boolean deleteFulfillmentRecord(Long id);

    IPage<ContractFulfillmentRecord> pageFulfillmentRecords(long current, long size, Long contractId);
}
