package io.github.iweidujiang.scaorder.rabbit;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 声明 Demo 交换机与队列，供 order 生产端投递。
 *
 * @author 苏渡苇
 * @since 2026-11-29
 */
@Configuration
public class DemoRabbitConfiguration {

    /**
     * @return Topic 交换机
     */
    @Bean
    public TopicExchange demoOrdersExchange() {
        return new TopicExchange(DemoRabbitNames.EXCHANGE, true, false);
    }

    /**
     * @return 消费队列
     */
    @Bean
    public Queue demoOrdersCreatedQueue() {
        return new Queue(DemoRabbitNames.QUEUE, true);
    }

    /**
     * @param demoOrdersCreatedQueue 队列
     * @param demoOrdersExchange     交换机
     * @return 绑定
     */
    @Bean
    public Binding demoOrdersCreatedBinding(Queue demoOrdersCreatedQueue, TopicExchange demoOrdersExchange) {
        return BindingBuilder.bind(demoOrdersCreatedQueue)
                .to(demoOrdersExchange)
                .with(DemoRabbitNames.ROUTING_KEY);
    }
}
