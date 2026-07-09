package com.scm.auth.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.auth.dto.SysDepartmentCreateRequest;
import com.scm.auth.dto.SysDepartmentUpdateRequest;
import com.scm.auth.entity.SysDepartment;
import com.scm.auth.service.SysDepartmentService;
import com.scm.common.response.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@Tag(name = "部门管理")
@RestController
@RequestMapping("/api/system/departments")
public class SysDepartmentController {

    private final SysDepartmentService sysDepartmentService;

    public SysDepartmentController(SysDepartmentService sysDepartmentService) {
        this.sysDepartmentService = sysDepartmentService;
    }

    @Operation(summary = "创建部门")
    @PostMapping
    public Result<SysDepartment> create(@Valid @RequestBody SysDepartmentCreateRequest request) {
        return Result.success(sysDepartmentService.createDepartment(request));
    }

    @Operation(summary = "更新部门")
    @PutMapping("/{id}")
    public Result<SysDepartment> update(@PathVariable Long id, @Valid @RequestBody SysDepartmentUpdateRequest request) {
        return Result.success(sysDepartmentService.updateDepartment(id, request));
    }

    @Operation(summary = "删除部门")
    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(sysDepartmentService.deleteDepartment(id));
    }

    @Operation(summary = "分页查询部门")
    @GetMapping
    public Result<IPage<SysDepartment>> page(@RequestParam(defaultValue = "1") long current,
                                             @RequestParam(defaultValue = "10") long size,
                                             @RequestParam(required = false) String keyword) {
        return Result.success(sysDepartmentService.pageDepartments(current, size, keyword));
    }

    @Operation(summary = "查询部门详情")
    @GetMapping("/{id}")
    public Result<SysDepartment> getById(@PathVariable Long id) {
        return Result.success(sysDepartmentService.getById(id));
    }
}
