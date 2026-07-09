package com.scm.auth.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.scm.auth.dto.SysDepartmentCreateRequest;
import com.scm.auth.dto.SysDepartmentUpdateRequest;
import com.scm.auth.entity.SysDepartment;

public interface SysDepartmentService extends IService<SysDepartment> {

    SysDepartment createDepartment(SysDepartmentCreateRequest request);

    SysDepartment updateDepartment(Long id, SysDepartmentUpdateRequest request);

    boolean deleteDepartment(Long id);

    IPage<SysDepartment> pageDepartments(long current, long size, String keyword);
}
