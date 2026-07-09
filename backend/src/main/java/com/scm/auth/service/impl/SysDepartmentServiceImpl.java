package com.scm.auth.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.scm.auth.dto.SysDepartmentCreateRequest;
import com.scm.auth.dto.SysDepartmentUpdateRequest;
import com.scm.auth.entity.SysDepartment;
import com.scm.auth.mapper.SysDepartmentMapper;
import com.scm.auth.service.SysDepartmentService;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class SysDepartmentServiceImpl extends ServiceImpl<SysDepartmentMapper, SysDepartment>
        implements SysDepartmentService {

    @Override
    public SysDepartment createDepartment(SysDepartmentCreateRequest request) {
        if (lambdaQuery().eq(SysDepartment::getDeptCode, request.getDeptCode()).count() > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该部门编码已存在");
        }
        SysDepartment entity = new SysDepartment();
        entity.setDeptCode(request.getDeptCode());
        entity.setDeptName(request.getDeptName());
        entity.setParentId(request.getParentId());
        entity.setSort(request.getSort());
        entity.setDeptStatus(StringUtils.hasText(request.getDeptStatus()) ? request.getDeptStatus() : "ACTIVE");
        save(entity);
        return entity;
    }

    @Override
    public SysDepartment updateDepartment(Long id, SysDepartmentUpdateRequest request) {
        SysDepartment entity = getById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (lambdaQuery().eq(SysDepartment::getDeptCode, request.getDeptCode())
                .ne(SysDepartment::getId, id).count() > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "该部门编码已存在");
        }
        entity.setDeptCode(request.getDeptCode());
        entity.setDeptName(request.getDeptName());
        entity.setParentId(request.getParentId());
        entity.setSort(request.getSort());
        entity.setDeptStatus(request.getDeptStatus());
        updateById(entity);
        return entity;
    }

    @Override
    public boolean deleteDepartment(Long id) {
        if (getById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return removeById(id);
    }

    @Override
    public IPage<SysDepartment> pageDepartments(long current, long size, String keyword) {
        return page(new Page<>(current, size), Wrappers.<SysDepartment>lambdaQuery()
                .and(StringUtils.hasText(keyword), w -> w.like(SysDepartment::getDeptCode, keyword)
                        .or().like(SysDepartment::getDeptName, keyword))
                .orderByAsc(SysDepartment::getSort)
                .orderByDesc(SysDepartment::getId));
    }
}
