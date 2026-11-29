package io.github.iweidujiang.scauser.rabbit;

/**
 * Demo Rabbit 交换机 / 队列 / 路由键（与 sca-order 保持一致）。
 *
 * @author 苏渡苇
 * @since 2026-11-29
 */
public final class DemoRabbitNames {

    /** 交换机 */
    public static final String EXCHANGE = "sca.demo.orders";

    /** 路由键 */
    public static final String ROUTING_KEY = "order.created";

    /** 队列 */
    public static final String QUEUE = "sca.demo.orders.created";

    /** 故意触发消费失败的 payload 前缀 */
    public static final String FAIL_PREFIX = "FAIL:";

    private DemoRabbitNames() {
    }
}
