package com.scm.audit.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.scm.audit.dto.OperationLogQueryRequest;
import com.scm.audit.entity.OperationLog;

/**
 * 审计日志查询服务。
 *
 * @author 赵泽全
 */
public interface OperationLogService {

    /**
     * 分页查询审计日志，支持按操作人、操作类型、业务类型、时间范围、操作结果筛选。
     *
     * @param current 当前页
     * @param size    每页条数
     * @param query   筛选条件
     * @return 分页结果
     */
    IPage<OperationLog> pageQuery(long current, long size, OperationLogQueryRequest query);
}
