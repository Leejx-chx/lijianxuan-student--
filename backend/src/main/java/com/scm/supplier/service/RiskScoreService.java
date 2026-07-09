package com.scm.supplier.service;

import com.scm.supplier.dto.RiskProfile;

/**
 * 供应商风险评分服务（US-1.3）。
 *
 * <p>依据资质、未处理预警、绩效记录计算三因子并加权得综合分，
 * 同时把综合分/等级回写供应商主档（资质上传或审核后自动触发重算）。</p>
 */
public interface RiskScoreService {

    /**
     * 计算并持久化某供应商的综合风险画像。
     *
     * @param supplierId 供应商 ID
     * @return 风险画像（含三因子、综合分、等级、中文说明）
     */
    RiskProfile evaluate(Long supplierId);
}
