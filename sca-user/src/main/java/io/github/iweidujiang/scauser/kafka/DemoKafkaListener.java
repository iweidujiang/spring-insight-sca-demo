package io.github.iweidujiang.scauser.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Demo 消费端：处理订单服务投递的消息。
 *
 * @author 苏渡苇
 * @since 2026-12-09
 */
@Component
public class DemoKafkaListener {

    private static final Logger log = LoggerFactory.getLogger(DemoKafkaListener.class);

    private final DemoKafkaConsumeStore store;

    /**
     * @param store 最近消费记录
     */
    public DemoKafkaListener(DemoKafkaConsumeStore store) {
        this.store = store;
    }

    /**
     * 消费订单消息；以失败前缀开头时故意抛错。
     *
     * @param payload 消息体
     */
    @KafkaListener(topics = DemoKafkaNames.TOPIC, groupId = DemoKafkaNames.GROUP)
    public void onOrder(String payload) {
        String body = payload == null ? "" : payload;
        if (body.startsWith(DemoKafkaNames.FAIL_PREFIX)) {
            log.warn("[demo-kafka] 故意失败: {}", body);
            throw new IllegalStateException("demo kafka consume fail: " + body);
        }
        store.record(body);
        log.info("[demo-kafka] consumed: {}", body);
    }
}
