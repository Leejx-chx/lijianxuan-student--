package com.scm.contract.service;

import com.scm.contract.dto.ContractParseRequest;
import com.scm.contract.entity.ContractReviewRecord;

public interface ContractAiReviewService {

    /**
     * 提交合同审查：把合同置为「审查中」并发消息交后台异步处理；
     * 没装/没启 RabbitMQ 时自动同步回落。立即返回，前端轮询 {@link #getReviewResult} 取最终结果。
     */
    ContractReviewRecord parseAndSave(ContractParseRequest request);

    /** 执行 AI 审查并写入审查记录（供 MQ 消费者异步或同步回落调用）。 */
    void processReview(Long contractId, String text);

    /** 查询单个合同的审查结果（前端轮询用；审查中/失败也会带状态返回）。 */
    ContractReviewRecord getReviewResult(Long contractId);
}
