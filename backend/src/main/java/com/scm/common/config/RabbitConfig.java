package com.scm.common.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 配置：声明「资质 OCR 异步解析」用到的交换机、队列与死信队列。
 *
 * <p>设计：业务队列 {@code qualification.ocr.queue} 绑定到业务交换机；
 * 当消息被消费者最终拒绝（重试耗尽）时，自动转投到死信交换机 → 死信队列
 * {@code qualification.ocr.dlq}，由死信消费者把对应记录标记为「解析失败」，
 * 避免静默丢数据。</p>
 */
@Configuration
public class RabbitConfig {

    /** 业务交换机 / 队列 / 路由键 */
    public static final String EXCHANGE = "scm.ai.exchange";
    public static final String QUALIFICATION_OCR_QUEUE = "qualification.ocr.queue";
    public static final String QUALIFICATION_OCR_ROUTING_KEY = "qualification.ocr";

    /** 合同 AI 审查：业务队列 / 路由键 / 死信队列 / 死信路由键 */
    public static final String CONTRACT_REVIEW_QUEUE = "contract.review.queue";
    public static final String CONTRACT_REVIEW_ROUTING_KEY = "contract.review";
    public static final String CONTRACT_REVIEW_DLQ = "contract.review.dlq";
    public static final String CONTRACT_REVIEW_DLQ_ROUTING_KEY = "contract.review.dead";

    /** 死信交换机 / 队列 / 路由键 */
    public static final String DLX = "scm.ai.dlx";
    public static final String QUALIFICATION_OCR_DLQ = "qualification.ocr.dlq";
    public static final String QUALIFICATION_OCR_DLQ_ROUTING_KEY = "qualification.ocr.dead";

    @Bean
    public DirectExchange aiExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange aiDlx() {
        return new DirectExchange(DLX, true, false);
    }

    /** 业务队列：配置死信路由，消息被拒绝后转投死信交换机 */
    @Bean
    public Queue qualificationOcrQueue() {
        return QueueBuilder.durable(QUALIFICATION_OCR_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX)
                .withArgument("x-dead-letter-routing-key", QUALIFICATION_OCR_DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue qualificationOcrDlq() {
        return QueueBuilder.durable(QUALIFICATION_OCR_DLQ).build();
    }

    @Bean
    public Binding qualificationOcrBinding() {
        return BindingBuilder.bind(qualificationOcrQueue())
                .to(aiExchange()).with(QUALIFICATION_OCR_ROUTING_KEY);
    }

    @Bean
    public Binding qualificationOcrDlqBinding() {
        return BindingBuilder.bind(qualificationOcrDlq())
                .to(aiDlx()).with(QUALIFICATION_OCR_DLQ_ROUTING_KEY);
    }

    /** 合同审查业务队列：同样配死信路由 */
    @Bean
    public Queue contractReviewQueue() {
        return QueueBuilder.durable(CONTRACT_REVIEW_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX)
                .withArgument("x-dead-letter-routing-key", CONTRACT_REVIEW_DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue contractReviewDlq() {
        return QueueBuilder.durable(CONTRACT_REVIEW_DLQ).build();
    }

    @Bean
    public Binding contractReviewBinding() {
        return BindingBuilder.bind(contractReviewQueue())
                .to(aiExchange()).with(CONTRACT_REVIEW_ROUTING_KEY);
    }

    @Bean
    public Binding contractReviewDlqBinding() {
        return BindingBuilder.bind(contractReviewDlq())
                .to(aiDlx()).with(CONTRACT_REVIEW_DLQ_ROUTING_KEY);
    }

    /** 用 JSON 序列化消息体，便于在 RabbitMQ 管理台肉眼查看 */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
