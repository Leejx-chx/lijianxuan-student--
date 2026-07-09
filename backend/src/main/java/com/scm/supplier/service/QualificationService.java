package com.scm.supplier.service;

import com.scm.supplier.dto.QualificationOcrResult;
import com.scm.supplier.entity.SupplierQualification;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 供应商资质服务：上传识别入库、查询、人工审核。
 */
public interface QualificationService {

    /**
     * 上传资质文件 → 落「解析中」记录 → 发消息交后台异步 OCR；
     * 没装/没启 RabbitMQ 时自动回落为同步解析。立即返回，前端轮询 {@link #getResult} 取最终结果。
     */
    QualificationOcrResult recognizeAndSave(Long supplierId, MultipartFile file);

    /** 执行 OCR 解析并回填资质记录（供 MQ 消费者异步或同步回落调用）。 */
    void processOcr(Long qualificationId);

    /** 查询单条资质的识别结果（前端轮询用；解析中/失败也会带状态返回）。 */
    QualificationOcrResult getResult(Long qualificationId);

    /** 查询某供应商的资质列表。 */
    List<SupplierQualification> listBySupplier(Long supplierId);

    /** 人工审核：通过 / 驳回。 */
    SupplierQualification audit(Long qualificationId, boolean pass, String remark);
}
