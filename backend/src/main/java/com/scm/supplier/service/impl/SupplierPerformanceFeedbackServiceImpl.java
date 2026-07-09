package com.scm.supplier.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.scm.audit.entity.OperationLog;
import com.scm.audit.mapper.OperationLogMapper;
import com.scm.auth.entity.SysUser;
import com.scm.auth.mapper.SysUserMapper;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import com.scm.supplier.dto.SupplierPerformanceFeedbackItem;
import com.scm.supplier.dto.SupplierPerformanceFeedbackResponse;
import com.scm.supplier.entity.Supplier;
import com.scm.supplier.entity.SupplierPerformance;
import com.scm.supplier.mapper.SupplierMapper;
import com.scm.supplier.mapper.SupplierPerformanceMapper;
import com.scm.supplier.service.SupplierPerformanceFeedbackService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class SupplierPerformanceFeedbackServiceImpl implements SupplierPerformanceFeedbackService {

    private static final BigDecimal DECLINE_THRESHOLD = BigDecimal.valueOf(80);
    private static final String USER_TYPE_SUPPLIER = "SUPPLIER";
    private static final String ACCOUNT_ACTIVE = "ACTIVE";

    private final SysUserMapper sysUserMapper;
    private final SupplierMapper supplierMapper;
    private final SupplierPerformanceMapper supplierPerformanceMapper;
    private final OperationLogMapper operationLogMapper;

    public SupplierPerformanceFeedbackServiceImpl(
            SysUserMapper sysUserMapper,
            SupplierMapper supplierMapper,
            SupplierPerformanceMapper supplierPerformanceMapper,
            OperationLogMapper operationLogMapper) {
        this.sysUserMapper = sysUserMapper;
        this.supplierMapper = supplierMapper;
        this.supplierPerformanceMapper = supplierPerformanceMapper;
        this.operationLogMapper = operationLogMapper;
    }

    @Override
    public SupplierPerformanceFeedbackResponse getMine(Long currentUserId, String currentUsername) {
        SysUser currentUser = requireSupplierUser(currentUserId, currentUsername);
        return buildFeedback(currentUser.getSupplierId());
    }

    @Override
    public SupplierPerformanceFeedbackResponse getBySupplierId(Long currentUserId, String currentUsername, Long supplierId) {
        SysUser currentUser = requireSupplierUser(currentUserId, currentUsername);
        if (supplierId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST);
        }
        if (!supplierId.equals(currentUser.getSupplierId())) {
            recordForbiddenAudit(currentUser, supplierId);
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "供应商只能查看自身绩效数据");
        }
        return buildFeedback(supplierId);
    }

    private SysUser requireSupplierUser(Long currentUserId, String currentUsername) {
        if (currentUserId == null && !StringUtils.hasText(currentUsername)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }

        SysUser user = null;
        if (currentUserId != null) {
            user = sysUserMapper.selectById(currentUserId);
        }
        if (user == null && StringUtils.hasText(currentUsername)) {
            user = sysUserMapper.selectOne(
                    Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, currentUsername));
        }
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        if (!USER_TYPE_SUPPLIER.equalsIgnoreCase(user.getUserType())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "仅供应商账号可访问供应商绩效反馈");
        }
        if (!ACCOUNT_ACTIVE.equalsIgnoreCase(user.getAccountStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_FROZEN);
        }
        if (user.getSupplierId() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "当前供应商账号未绑定供应商档案");
        }
        return user;
    }

    private SupplierPerformanceFeedbackResponse buildFeedback(Long supplierId) {
        Supplier supplier = supplierMapper.selectById(supplierId);
        if (supplier == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }

        List<SupplierPerformance> records = supplierPerformanceMapper.selectList(
                Wrappers.<SupplierPerformance>lambdaQuery()
                        .eq(SupplierPerformance::getSupplierId, supplierId)
                        .orderByDesc(SupplierPerformance::getEvaluationTime)
                        .orderByDesc(SupplierPerformance::getId));

        SupplierPerformanceFeedbackResponse response = new SupplierPerformanceFeedbackResponse();
        response.setSupplierId(supplier.getId());
        response.setSupplierName(supplier.getSupplierName());
        response.setRiskLevel(supplier.getRiskLevel());
        response.setRiskScore(supplier.getRiskScore());
        response.setRiskStatusText(toRiskStatusText(supplier.getRiskLevel()));
        response.setPerformanceScore(calculateAverageScore(records));

        List<SupplierPerformanceFeedbackItem> items = records.stream()
                .map(this::toFeedbackItem)
                .toList();
        List<SupplierPerformanceFeedbackItem> declinedItems = items.stream()
                .filter(item -> Boolean.TRUE.equals(item.getDeclined()))
                .toList();

        response.setItems(items);
        response.setDeclinedItems(declinedItems);
        fillSummary(response);
        return response;
    }

    private SupplierPerformanceFeedbackItem toFeedbackItem(SupplierPerformance record) {
        SupplierPerformanceFeedbackItem item = new SupplierPerformanceFeedbackItem();
        item.setId(record.getId());
        item.setEvaluationDimension(record.getEvaluationDimension());
        item.setScore(record.getScore());
        item.setPerformanceLevel(record.getPerformanceLevel());
        item.setDeclined(isDeclined(record));
        item.setDeductionReason(resolveDeductionReason(record));
        item.setImprovementDirection(resolveImprovementDirection(record));
        item.setEvaluator(record.getEvaluator());
        item.setEvaluationTime(record.getEvaluationTime());
        return item;
    }

    private boolean isDeclined(SupplierPerformance record) {
        if (record.getScore() != null && record.getScore().compareTo(DECLINE_THRESHOLD) < 0) {
            return true;
        }
        String level = record.getPerformanceLevel();
        return StringUtils.hasText(level)
                && (level.contains("下滑")
                || level.contains("待改进")
                || level.contains("不合格")
                || level.contains("风险")
                || level.contains("较差")
                || level.equalsIgnoreCase("C")
                || level.equalsIgnoreCase("D"));
    }

    private String resolveDeductionReason(SupplierPerformance record) {
        if (StringUtils.hasText(record.getDeductionReason())) {
            return record.getDeductionReason();
        }
        if (StringUtils.hasText(record.getEvaluationRemark())) {
            return record.getEvaluationRemark();
        }
        if (record.getScore() != null && record.getScore().compareTo(DECLINE_THRESHOLD) < 0) {
            return "该评分项低于80分，需供应商补充说明并制定整改计划";
        }
        return "暂无扣分项";
    }

    private String resolveImprovementDirection(SupplierPerformance record) {
        if (StringUtils.hasText(record.getImprovementDirection())) {
            return record.getImprovementDirection();
        }

        String dimension = record.getEvaluationDimension();
        if (!StringUtils.hasText(dimension)) {
            return "保持当前合作表现，按期复盘绩效指标";
        }
        if (dimension.contains("交付") || dimension.contains("履约")) {
            return "优化排产与物流计划，提前同步延期风险，确保关键节点按期完成";
        }
        if (dimension.contains("质量")) {
            return "加强出厂检验和批次追溯，对异常批次提交8D整改报告";
        }
        if (dimension.contains("响应") || dimension.contains("服务")) {
            return "明确专属对接人，缩短问题响应时间并建立闭环反馈机制";
        }
        if (dimension.contains("资质")) {
            return "及时更新即将到期资质，补齐缺失证照并提交复核";
        }
        return "针对该评分项提交整改计划，并在下一评价周期跟踪改进效果";
    }

    private BigDecimal calculateAverageScore(List<SupplierPerformance> records) {
        List<BigDecimal> scores = records.stream()
                .map(SupplierPerformance::getScore)
                .filter(score -> score != null)
                .toList();
        if (scores.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = scores.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return total.divide(BigDecimal.valueOf(scores.size()), 2, RoundingMode.HALF_UP);
    }

    private void fillSummary(SupplierPerformanceFeedbackResponse response) {
        if (response.getItems().isEmpty()) {
            response.setSummary("暂无绩效评价记录");
            response.setProblemDescription("当前供应商尚未产生绩效下滑项");
            response.setImprovementAdvice("保持资料更新，等待下一评价周期形成绩效反馈");
            return;
        }

        if (response.getDeclinedItems().isEmpty()) {
            response.setSummary("绩效表现稳定，暂无明显下滑项");
            response.setProblemDescription("当前绩效评分未触发下滑预警");
            response.setImprovementAdvice("继续保持交付、质量和服务响应水平，按期参与绩效复盘");
            return;
        }

        SupplierPerformanceFeedbackItem first = response.getDeclinedItems().get(0);
        String dimension = StringUtils.hasText(first.getEvaluationDimension()) ? first.getEvaluationDimension() : "绩效评分项";
        response.setSummary("存在" + response.getDeclinedItems().size() + "项绩效下滑项，需重点改进");
        response.setProblemDescription(dimension + "存在扣分：" + first.getDeductionReason());
        response.setImprovementAdvice(first.getImprovementDirection());
    }

    private String toRiskStatusText(String riskLevel) {
        if ("HIGH".equals(riskLevel)) {
            return "高风险";
        }
        if ("MEDIUM".equalsIgnoreCase(riskLevel)) {
            return "中风险";
        }
        if ("LOW".equalsIgnoreCase(riskLevel)) {
            return "低风险";
        }
        return "HIGH".equalsIgnoreCase(riskLevel) ? "高风险" : "未评级";
    }

    private void recordForbiddenAudit(SysUser currentUser, Long requestedSupplierId) {
        LocalDateTime now = LocalDateTime.now();
        OperationLog log = new OperationLog();
        log.setOperatorId(currentUser.getId());
        log.setOperatorRole(currentUser.getUserType());
        log.setOperationType("SUPPLIER_PERFORMANCE_ACCESS_DENIED");
        log.setBizType("SUPPLIER_PERFORMANCE");
        log.setBizId(requestedSupplierId);
        log.setBeforeValue("ownSupplierId=" + currentUser.getSupplierId());
        log.setAfterValue("requestedSupplierId=" + requestedSupplierId);
        log.setOperationResult("FAIL");
        log.setFailReason("供应商账号尝试访问非所属供应商绩效数据");
        log.setOperationTime(now);
        log.setCreatedTime(now);
        log.setTraceId(UUID.randomUUID().toString().replace("-", ""));
        operationLogMapper.insert(log);
    }
}
