package io.github.iweidujiang.scaorder.kafka;

/**
 * Demo Kafka 主题与消费组（与 sca-user 保持一致）。
 *
 * @author 苏渡苇
 * @since 2026-12-09
 */
public final class DemoKafkaNames {

    /** 主题 */
    public static final String TOPIC = "sca.demo.orders";

    /** 消费组 */
    public static final String GROUP = "sca-demo-user";

    /** 故意触发消费失败的消息前缀 */
    public static final String FAIL_PREFIX = "FAIL:";

    private DemoKafkaNames() {
    }
}
