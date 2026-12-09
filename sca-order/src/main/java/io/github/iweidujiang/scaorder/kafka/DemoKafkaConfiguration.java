package io.github.iweidujiang.scaorder.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * 声明造数主题，便于订单服务启动后就能发送。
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
}
