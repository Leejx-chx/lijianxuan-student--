package com.scm.ai.mq;

import com.scm.common.config.RabbitConfig;
import com.scm.contract.entity.Contract;
import com.scm.contract.service.ContractAiReviewService;
import com.scm.contract.service.ContractService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 合同 AI 审查异步消费者。
 * <ul>
 *   <li>正常队列：收到消息 → 调用审查逻辑；抛异常触发监听器重试，耗尽后转死信。</li>
 *   <li>死信队列：把合同审查状态标记为「审查失败」，便于前端展示与人工介入。</li>
 * </ul>
 */
@Slf4j
@Component
public class ContractReviewConsumer {

    private final ContractAiReviewService contractAiReviewService;
    private final ContractService contractService;

    public ContractReviewConsumer(ContractAiReviewService contractAiReviewService,
                                  ContractService contractService) {
        this.contractAiReviewService = contractAiReviewService;
        this.contractService = contractService;
    }

    @RabbitListener(queues = RabbitConfig.CONTRACT_REVIEW_QUEUE)
    public void onMessage(ContractReviewMessage message) {
        log.info("收到合同审查消息: contractId={}", message.getContractId());
        contractAiReviewService.processReview(message.getContractId(), message.getText());
    }

    /** 死信兜底：审查最终失败，标记合同 reviewStatus = REVIEW_FAILED */
    @RabbitListener(queues = RabbitConfig.CONTRACT_REVIEW_DLQ)
    public void onDead(ContractReviewMessage message) {
        Long id = message.getContractId();
        log.warn("合同审查进入死信队列，标记审查失败: contractId={}", id);
        Contract contract = contractService.getById(id);
        if (contract != null) {
            contract.setReviewStatus("REVIEW_FAILED");
            contractService.updateById(contract);
        }
    }
}
