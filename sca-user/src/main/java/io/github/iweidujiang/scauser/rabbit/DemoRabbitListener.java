package io.github.iweidujiang.scauser.rabbit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Demo 消费端：处理 order 投递的消息，供 Rabbit CONSUMER Span 造数。
 *
 * @author 苏渡苇
 * @since 2026-11-29
 */
@Component
public class DemoRabbitListener {

    private static final Logger log = LoggerFactory.getLogger(DemoRabbitListener.class);

    private final DemoRabbitConsumeStore store;

    /**
     * @param store 最近消费记录
     */
    public DemoRabbitListener(DemoRabbitConsumeStore store) {
        this.store = store;
    }

    /**
     * 消费订单创建消息；payload 以 {@link DemoRabbitNames#FAIL_PREFIX} 开头时故意失败。
     *
     * @param payload 消息体
     */
    @RabbitListener(queues = DemoRabbitNames.QUEUE)
    public void onOrderCreated(String payload) {
        String body = payload == null ? "" : payload;
        if (body.startsWith(DemoRabbitNames.FAIL_PREFIX)) {
            log.warn("[demo-rabbit] 故意失败: {}", body);
            throw new IllegalStateException("demo rabbit consume fail: " + body);
        }
        store.record(body);
        log.info("[demo-rabbit] consumed: {}", body);
    }
}
