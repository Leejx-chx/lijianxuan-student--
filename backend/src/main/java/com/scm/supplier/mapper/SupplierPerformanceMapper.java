package com.scm.supplier.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.scm.supplier.entity.SupplierPerformance;
import org.apache.ibatis.annotations.Mapper;

/**
 * 供应商绩效 Mapper（风险评分读取绩效因子用，亦供绩效反馈服务使用）。
 */
@Mapper
public interface SupplierPerformanceMapper extends BaseMapper<SupplierPerformance> {
}
