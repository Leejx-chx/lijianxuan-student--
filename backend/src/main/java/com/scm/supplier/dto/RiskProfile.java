package com.scm.supplier.dto;

import lombok.Data;

/**
 * 供应商综合风险画像（US-1.3）。
 *
 * <p>三因子均为 0~100，越高越安全；综合分由三因子加权得出，
 * 等级由综合分派生（≥80 低 / 60~79 中 / &lt;60 高）。前端风险画像页直接消费。</p>
 */
@Data
public class RiskProfile {

    /** 供应商 ID（字符串，避免雪花 ID 精度丢失） */
    private String supplierId;

    /** 综合风险评分（0~100，越高越安全） */
    private int riskScore;

    /** 风险等级：LOW / MEDIUM / HIGH */
    private String riskLevel;

    /** 资质因子（0~100） */
    private int factorQualification;

    /** 绩效因子（0~100） */
    private int factorPerformance;

    /** 履约因子（0~100） */
    private int factorContract;

    /** 资质总体状态（取最严重）：VALID / EXPIRING / EXPIRED / PENDING */
    private String qualificationStatus;

    /** 未处理预警条数 */
    private int warningCount;

    /** 自动生成的中文风险说明 */
    private String riskBasis;
}
