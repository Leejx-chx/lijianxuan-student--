package com.scm.contract.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scm.contract.dto.ContractReviewRecordCreateRequest;
import com.scm.contract.dto.ContractReviewRecordUpdateRequest;
import com.scm.contract.entity.ContractReviewRecord;

public interface ContractReviewRecordService extends IService<ContractReviewRecord> {

    ContractReviewRecord createReviewRecord(ContractReviewRecordCreateRequest request);

    ContractReviewRecord updateReviewRecord(Long id, ContractReviewRecordUpdateRequest request);

    boolean deleteReviewRecord(Long id);

    IPage<ContractReviewRecord> pageReviewRecords(long current, long size, Long contractId);
}
