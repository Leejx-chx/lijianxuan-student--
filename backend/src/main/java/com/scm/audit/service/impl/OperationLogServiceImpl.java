package com.scm.audit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scm.audit.dto.OperationLogQueryRequest;
import com.scm.audit.entity.OperationLog;
import com.scm.audit.mapper.OperationLogMapper;
import com.scm.audit.service.OperationLogService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 审计日志查询服务实现。
 * <p>
 * 使用 MyBatis-Plus 动态 LambdaQueryWrapper 构建多条件查询，
 * 按 operation_time 降序排列，确保最近操作在最前。
 * </p>
 *
 * @author 赵泽全
 */
@Service
public class OperationLogServiceImpl implements OperationLogService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final OperationLogMapper operationLogMapper;

    public OperationLogServiceImpl(OperationLogMapper operationLogMapper) {
        this.operationLogMapper = operationLogMapper;
    }

    @Override
    public IPage<OperationLog> pageQuery(long current, long size, OperationLogQueryRequest query) {
        Page<OperationLog> page = new Page<>(current, size);
        LambdaQueryWrapper<OperationLog> wrapper = Wrappers.<OperationLog>lambdaQuery()
                .eq(query.getOperatorId() != null,
                        OperationLog::getOperatorId, query.getOperatorId())
                .eq(StringUtils.hasText(query.getOperationType()),
                        OperationLog::getOperationType, query.getOperationType())
                .eq(StringUtils.hasText(query.getBizType()),
                        OperationLog::getBizType, query.getBizType())
                .eq(StringUtils.hasText(query.getOperationResult()),
                        OperationLog::getOperationResult, query.getOperationResult())
                .ge(StringUtils.hasText(query.getStartTime()),
                        OperationLog::getOperationTime, parseTime(query.getStartTime()))
                .le(StringUtils.hasText(query.getEndTime()),
                        OperationLog::getOperationTime, parseTime(query.getEndTime()))
                .orderByDesc(OperationLog::getOperationTime);
        return operationLogMapper.selectPage(page, wrapper);
    }

    private LocalDateTime parseTime(String time) {
        if (!StringUtils.hasText(time)) {
            return null;
        }
        try {
            return LocalDateTime.parse(time.trim(), FORMATTER);
        } catch (Exception e) {
            return null;
        }
    }
}
