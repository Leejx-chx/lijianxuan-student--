package com.scm.contract.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.common.response.Result;
import com.scm.contract.dto.ContractFulfillmentRecordCreateRequest;
import com.scm.contract.dto.ContractFulfillmentRecordUpdateRequest;
import com.scm.contract.entity.ContractFulfillmentRecord;
import com.scm.contract.service.ContractFulfillmentRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "合同履约记录")
@RestController
@RequestMapping("/api/contract-fulfillment-records")
public class ContractFulfillmentRecordController {

    private final ContractFulfillmentRecordService contractFulfillmentRecordService;

    public ContractFulfillmentRecordController(ContractFulfillmentRecordService contractFulfillmentRecordService) {
        this.contractFulfillmentRecordService = contractFulfillmentRecordService;
    }

    @Operation(summary = "创建合同履约记录")
    @PostMapping
    public Result<ContractFulfillmentRecord> create(@Valid @RequestBody ContractFulfillmentRecordCreateRequest request) {
        return Result.success(contractFulfillmentRecordService.createFulfillmentRecord(request));
    }

    @Operation(summary = "更新合同履约记录")
    @PutMapping("/{id}")
    public Result<ContractFulfillmentRecord> update(@PathVariable Long id,
                                                    @Valid @RequestBody ContractFulfillmentRecordUpdateRequest request) {
        return Result.success(contractFulfillmentRecordService.updateFulfillmentRecord(id, request));
    }

    @Operation(summary = "删除合同履约记录")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(contractFulfillmentRecordService.deleteFulfillmentRecord(id));
    }

    @Operation(summary = "分页查询合同履约记录")
    @GetMapping
    public Result<IPage<ContractFulfillmentRecord>> page(@RequestParam(defaultValue = "1") long current,
                                                         @RequestParam(defaultValue = "10") long size,
                                                         @RequestParam(required = false) Long contractId) {
        return Result.success(contractFulfillmentRecordService.pageFulfillmentRecords(current, size, contractId));
    }

    @Operation(summary = "查询合同履约记录详情")
    @GetMapping("/{id}")
    public Result<ContractFulfillmentRecord> getById(@PathVariable Long id) {
        return Result.success(contractFulfillmentRecordService.getById(id));
    }
}
