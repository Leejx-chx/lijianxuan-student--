package com.scm.ai.mq;

import lombok.Data;

/**
 * 资质 OCR 异步解析消息体。
 * 只携带资质记录 id，消费者据此从库里取记录、从磁盘读文件，
 * 保证消息小、不在队列里传大文件字节。
 */
@Data
public class QualificationOcrMessage {

    private Long qualificationId;

    public QualificationOcrMessage() {
    }

    public QualificationOcrMessage(Long qualificationId) {
        this.qualificationId = qualificationId;
    }
}
