package io.github.iweidujiang.scauser.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * 声明造数主题，并让故意失败的消息只处理一次。
 *
 * @author 苏渡苇
 * @since 2026-12-09
 */
@Configuration
public class DemoKafkaConfiguration {

    /**
     * @return 单分区主题
     */
    @Bean
    public NewTopic demoOrdersTopic() {
        return TopicBuilder.name(DemoKafkaNames.TOPIC).partitions(1).replicas(1).build();
    }

    /**
     * 失败后不再重试，避免同一条错误消息被反复消费。
     *
     * @return 错误处理器
     */
    @Bean
    public DefaultErrorHandler demoKafkaErrorHandler() {
        return new DefaultErrorHandler(new FixedBackOff(0L, 0L));
    }
}
