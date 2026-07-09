package com.scm.supplier.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import com.scm.contract.entity.Contract;
import com.scm.contract.entity.ContractFulfillmentRecord;
import com.scm.contract.mapper.ContractFulfillmentRecordMapper;
import com.scm.contract.mapper.ContractMapper;
import com.scm.supplier.dto.RiskProfile;
import com.scm.supplier.entity.Supplier;
import com.scm.supplier.entity.SupplierPerformance;
import com.scm.supplier.entity.SupplierQualification;
import com.scm.supplier.entity.SupplierRiskWarning;
import com.scm.supplier.mapper.SupplierMapper;
import com.scm.supplier.mapper.SupplierPerformanceMapper;
import com.scm.supplier.mapper.SupplierQualificationMapper;
import com.scm.supplier.mapper.SupplierRiskWarningMapper;
import com.scm.supplier.service.RiskScoreService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * 供应商风险评分服务实现（US-1.3 / US-2.4）。
 *
 * <p>评分模型（0~100，越高越安全）：</p>
 * <ul>
 *   <li>资质因子：满分 100，按资质状态扣分，再叠加未处理的资质类预警。</li>
 *   <li>绩效因子：取绩效记录均分；无记录则按中性 70。</li>
 *   <li>履约因子：基于真实合同履约与合同类预警计算；无数据则按中性 70。</li>
 *   <li>综合分 = 资质×0.4 + 绩效×0.3 + 履约×0.3，等级 ≥80 LOW / 60~79 MEDIUM / &lt;60 HIGH。</li>
 * </ul>
 *
 * <p>权重校准（迭代二）：迭代一阶段仅资质数据真实可靠，故资质占 0.5、绩效 0.3、履约 0.2。
 * 迭代二接入真实绩效（US-1.4）与合同履约（US-2.4）数据后，重新校准为 0.4/0.3/0.3——
 * 资质仍作为合规底线略高，绩效与履约权重相应提升，使综合分更真实反映三方面表现。</p>
 */
@Service
public class RiskScoreServiceImpl implements RiskScoreService {

    private static final double W_QUALIFICATION = 0.4;
    private static final double W_PERFORMANCE = 0.3;
    private static final double W_CONTRACT = 0.3;
    private static final int NEUTRAL = 70;

    private final SupplierMapper supplierMapper;
    private final SupplierQualificationMapper qualificationMapper;
    private final SupplierRiskWarningMapper riskWarningMapper;
    private final SupplierPerformanceMapper performanceMapper;
    private final ContractMapper contractMapper;
    private final ContractFulfillmentRecordMapper fulfillmentRecordMapper;

    public RiskScoreServiceImpl(SupplierMapper supplierMapper,
                                SupplierQualificationMapper qualificationMapper,
                                SupplierRiskWarningMapper riskWarningMapper,
                                SupplierPerformanceMapper performanceMapper,
                                ContractMapper contractMapper,
                                ContractFulfillmentRecordMapper fulfillmentRecordMapper) {
        this.supplierMapper = supplierMapper;
        this.qualificationMapper = qualificationMapper;
        this.riskWarningMapper = riskWarningMapper;
        this.performanceMapper = performanceMapper;
        this.contractMapper = contractMapper;
        this.fulfillmentRecordMapper = fulfillmentRecordMapper;
    }

    @Override
    public RiskProfile evaluate(Long supplierId) {
        Supplier supplier = supplierMapper.selectById(supplierId);
        if (supplier == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "供应商不存在");
        }

        List<SupplierQualification> quals = qualificationMapper.selectList(
                Wrappers.<SupplierQualification>lambdaQuery().eq(SupplierQualification::getSupplierId, supplierId));
        List<SupplierRiskWarning> warnings = riskWarningMapper.selectList(
                Wrappers.<SupplierRiskWarning>lambdaQuery()
                        .eq(SupplierRiskWarning::getSupplierId, supplierId)
                        .eq(SupplierRiskWarning::getWarningStatus, "PENDING"));
        List<SupplierPerformance> perfs = performanceMapper.selectList(
                Wrappers.<SupplierPerformance>lambdaQuery().eq(SupplierPerformance::getSupplierId, supplierId));
        List<Contract> contracts = contractMapper.selectList(
                Wrappers.<Contract>lambdaQuery().eq(Contract::getSupplierId, supplierId));

        List<SupplierRiskWarning> qualificationWarnings = warnings.stream()
                .filter(w -> "QUALIFICATION".equalsIgnoreCase(w.getBizType()))
                .toList();
        List<SupplierRiskWarning> contractWarnings = warnings.stream()
                .filter(w -> "CONTRACT".equalsIgnoreCase(w.getBizType()))
                .toList();

        int factorQualification = computeQualificationFactor(quals, qualificationWarnings);
        int factorPerformance = computePerformanceFactor(perfs);
        int factorContract = computeContractFactor(contracts, contractWarnings);

        int score = (int) Math.round(
                factorQualification * W_QUALIFICATION
                        + factorPerformance * W_PERFORMANCE
                        + factorContract * W_CONTRACT);
        String level = levelFromScore(score);
        String qualStatus = deriveQualStatus(quals);

        supplier.setRiskScore(BigDecimal.valueOf(score));
        supplier.setRiskLevel(level);
        supplierMapper.updateById(supplier);

        RiskProfile profile = new RiskProfile();
        profile.setSupplierId(String.valueOf(supplierId));
        profile.setRiskScore(score);
        profile.setRiskLevel(level);
        profile.setFactorQualification(factorQualification);
        profile.setFactorPerformance(factorPerformance);
        profile.setFactorContract(factorContract);
        profile.setQualificationStatus(qualStatus);
        profile.setWarningCount(warnings.size());
        profile.setRiskBasis(buildBasis(quals, qualificationWarnings, perfs, factorPerformance, contracts, contractWarnings, factorContract));
        return profile;
    }

    private int computeQualificationFactor(List<SupplierQualification> quals, List<SupplierRiskWarning> warnings) {
        if (quals.isEmpty()) {
            return NEUTRAL;
        }
        int score = 100;
        for (SupplierQualification q : quals) {
            String status = q.getQualificationStatus() == null ? "" : q.getQualificationStatus();
            switch (status) {
                case "EXPIRED" -> score -= 30;
                case "EXPIRING" -> score -= 15;
                case "PENDING" -> score -= 5;
                default -> {
                }
            }
        }
        for (SupplierRiskWarning warning : warnings) {
            String level = warning.getWarningLevel() == null ? "" : warning.getWarningLevel();
            switch (level) {
                case "HIGH" -> score -= 20;
                case "MEDIUM" -> score -= 10;
                case "LOW" -> score -= 5;
                default -> {
                }
            }
        }
        return clamp(score);
    }

    private int computePerformanceFactor(List<SupplierPerformance> perfs) {
        if (perfs.isEmpty()) {
            return NEUTRAL;
        }
        BigDecimal sum = BigDecimal.ZERO;
        int count = 0;
        for (SupplierPerformance p : perfs) {
            if (p.getScore() != null) {
                sum = sum.add(p.getScore());
                count++;
            }
        }
        if (count == 0) {
            return NEUTRAL;
        }
        int avg = sum.divide(BigDecimal.valueOf(count), 0, RoundingMode.HALF_UP).intValue();
        return clamp(avg);
    }

    private int computeContractFactor(List<Contract> contracts, List<SupplierRiskWarning> contractWarnings) {
        if (contracts.isEmpty()) {
            return NEUTRAL;
        }

        int score = 100;
        int recordCount = 0;
        int completedCount = 0;
        int onTimeCompletedCount = 0;
        int delayedStatusCount = 0;
        int overdueUnfinishedCount = 0;

        LocalDate today = LocalDate.now();
        for (Contract contract : contracts) {
            List<ContractFulfillmentRecord> records = fulfillmentRecordMapper.selectList(
                    Wrappers.<ContractFulfillmentRecord>lambdaQuery()
                            .eq(ContractFulfillmentRecord::getContractId, contract.getId()));
            for (ContractFulfillmentRecord record : records) {
                recordCount++;
                String status = record.getFulfillmentStatus() == null ? "" : record.getFulfillmentStatus();
                if ("COMPLETED".equalsIgnoreCase(status)) {
                    completedCount++;
                    if (record.getPlannedDate() == null
                            || record.getActualDate() == null
                            || !record.getActualDate().isAfter(record.getPlannedDate())) {
                        onTimeCompletedCount++;
                    }
                }
                if ("DELAYED".equalsIgnoreCase(status)) {
                    delayedStatusCount++;
                }
                if (record.getPlannedDate() != null
                        && record.getPlannedDate().isBefore(today)
                        && !"COMPLETED".equalsIgnoreCase(status)) {
                    overdueUnfinishedCount++;
                }
            }

            if (contract.getExpiryDate() != null && contract.getExpiryDate().isBefore(today)) {
                score -= 5;
            }
        }

        if (recordCount == 0) {
            score = NEUTRAL;
        } else {
            int completionRate = completedCount * 100 / recordCount;
            int onTimeRate = completedCount == 0 ? 60 : onTimeCompletedCount * 100 / completedCount;
            score -= Math.max(0, 100 - completionRate) / 4;
            score -= Math.max(0, 100 - onTimeRate) / 3;
            score -= delayedStatusCount * 8;
            score -= overdueUnfinishedCount * 10;
        }

        for (SupplierRiskWarning warning : contractWarnings) {
            String level = warning.getWarningLevel() == null ? "" : warning.getWarningLevel();
            switch (level) {
                case "HIGH" -> score -= 12;
                case "MEDIUM" -> score -= 6;
                case "LOW" -> score -= 3;
                default -> {
                }
            }
        }

        return clamp(score);
    }

    private int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }

    private String levelFromScore(int score) {
        if (score >= 80) {
            return "LOW";
        }
        if (score >= 60) {
            return "MEDIUM";
        }
        return "HIGH";
    }

    private String deriveQualStatus(List<SupplierQualification> quals) {
        if (quals.isEmpty()) {
            return "PENDING";
        }
        boolean expiring = false;
        boolean pending = false;
        for (SupplierQualification q : quals) {
            String status = q.getQualificationStatus();
            if ("EXPIRED".equals(status)) {
                return "EXPIRED";
            }
            if ("EXPIRING".equals(status)) {
                expiring = true;
            }
            if ("PENDING".equals(status)) {
                pending = true;
            }
        }
        if (expiring) {
            return "EXPIRING";
        }
        if (pending) {
            return "PENDING";
        }
        return "VALID";
    }

    private String buildBasis(List<SupplierQualification> quals,
                              List<SupplierRiskWarning> qualificationWarnings,
                              List<SupplierPerformance> perfs,
                              int factorPerformance,
                              List<Contract> contracts,
                              List<SupplierRiskWarning> contractWarnings,
                              int factorContract) {
        StringBuilder sb = new StringBuilder();

        if (quals.isEmpty()) {
            sb.append("该供应商暂无资质记录，资质完整性待补充。");
        } else {
            long expired = quals.stream().filter(q -> "EXPIRED".equals(q.getQualificationStatus())).count();
            long expiring = quals.stream().filter(q -> "EXPIRING".equals(q.getQualificationStatus())).count();
            long pending = quals.stream().filter(q -> "PENDING".equals(q.getQualificationStatus())).count();
            sb.append("共有 ").append(quals.size()).append(" 项资质");
            if (expired > 0) {
                sb.append("，其中 ").append(expired).append(" 项已过期");
            }
            if (expiring > 0) {
                sb.append("，").append(expiring).append(" 项即将到期");
            }
            if (pending > 0) {
                sb.append("，").append(pending).append(" 项待审核");
            }
            if (expired == 0 && expiring == 0 && pending == 0) {
                sb.append("，当前均在有效期内");
            }
            sb.append("。");
        }

        if (!qualificationWarnings.isEmpty()) {
            sb.append("当前有 ").append(qualificationWarnings.size()).append(" 条未处理资质预警。");
        }

        if (perfs.isEmpty()) {
            sb.append("暂无绩效评估记录，绩效因子按中性计。");
        } else {
            sb.append("绩效因子约 ").append(factorPerformance).append(" 分。");
        }

        if (contracts.isEmpty()) {
            sb.append("暂无关联合同履约数据，履约因子按中性计。");
        } else {
            sb.append("已纳入 ").append(contracts.size()).append(" 份合同的履约情况，履约因子约 ")
                    .append(factorContract).append(" 分。");
            if (!contractWarnings.isEmpty()) {
                sb.append("当前有 ").append(contractWarnings.size()).append(" 条未处理合同/履约预警。");
            }
        }
        return sb.toString();
    }
}
