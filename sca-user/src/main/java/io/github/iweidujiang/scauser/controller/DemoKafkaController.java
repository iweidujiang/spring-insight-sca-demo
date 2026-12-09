package io.github.iweidujiang.scauser.controller;

import io.github.iweidujiang.scauser.kafka.DemoKafkaConsumeStore;
import io.github.iweidujiang.scauser.kafka.DemoKafkaNames;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Kafka 消费端造数辅助：查看最近成功消费。
 *
 * @author 苏渡苇
 * @since 2026-12-09
 */
@RestController
@RequestMapping("/user/kafka")
public class DemoKafkaController {

    private final DemoKafkaConsumeStore store;

    /**
     * @param store 消费记录
     */
    public DemoKafkaController(DemoKafkaConsumeStore store) {
        this.store = store;
    }

    /**
     * @return 主题、消费组与最近成功消息
     */
    @GetMapping("/recent")
    public Map<String, Object> recent() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("topic", DemoKafkaNames.TOPIC);
        body.put("group", DemoKafkaNames.GROUP);
        body.put("items", store.recent());
        return body;
    }
}
