package com.scm.ai.mq;

import lombok.Data;

/**
 * 合同 AI 审查异步消息体。
 * 携带合同 id，以及可选的审查文本（用户在前端粘贴的文本）；
 * text 为空时消费者从合同文件中提取文本。
 */
@Data
public class ContractReviewMessage {

    private Long contractId;

    private String text;

    public ContractReviewMessage() {
    }

    public ContractReviewMessage(Long contractId, String text) {
        this.contractId = contractId;
        this.text = text;
    }
}
