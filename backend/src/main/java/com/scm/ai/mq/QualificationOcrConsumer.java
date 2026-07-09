package com.scm.ai.mq;

import com.scm.common.config.RabbitConfig;
import com.scm.supplier.entity.SupplierQualification;
import com.scm.supplier.mapper.SupplierQualificationMapper;
import com.scm.supplier.service.QualificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 资质 OCR 异步消费者。
 * <ul>
 *   <li>正常队列：收到消息 → 调用业务逻辑解析；抛异常会触发监听器重试，
 *       重试耗尽后消息转投死信队列。</li>
 *   <li>死信队列：把对应记录标记为「解析失败」，便于前端展示与人工介入。</li>
 * </ul>
 */
@Slf4j
@Component
public class QualificationOcrConsumer {

    private final QualificationService qualificationService;
    private final SupplierQualificationMapper qualificationMapper;

    public QualificationOcrConsumer(QualificationService qualificationService,
                                    SupplierQualificationMapper qualificationMapper) {
        this.qualificationService = qualificationService;
        this.qualificationMapper = qualificationMapper;
    }

    @RabbitListener(queues = RabbitConfig.QUALIFICATION_OCR_QUEUE)
    public void onMessage(QualificationOcrMessage message) {
        log.info("收到资质OCR消息: qualificationId={}", message.getQualificationId());
        qualificationService.processOcr(message.getQualificationId());
    }

    /** 死信兜底：解析最终失败，标记记录为 PARSE_FAILED */
    @RabbitListener(queues = RabbitConfig.QUALIFICATION_OCR_DLQ)
    public void onDead(QualificationOcrMessage message) {
        Long id = message.getQualificationId();
        log.warn("资质OCR进入死信队列，标记解析失败: qualificationId={}", id);
        SupplierQualification q = qualificationMapper.selectById(id);
        if (q != null) {
            q.setQualificationStatus("PARSE_FAILED");
            qualificationMapper.updateById(q);
        }
    }
}
