package io.github.iweidujiang.scauser.controller;

import io.github.iweidujiang.scauser.rabbit.DemoRabbitConsumeStore;
import io.github.iweidujiang.scauser.rabbit.DemoRabbitNames;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Rabbit 消费端造数辅助：查看最近消费记录。
 *
 * @author 苏渡苇
 * @since 2026-11-29
 */
@RestController
@RequestMapping("/user/rabbit")
public class DemoRabbitController {

    private final DemoRabbitConsumeStore store;

    /**
     * @param store 消费记录
     */
    public DemoRabbitController(DemoRabbitConsumeStore store) {
        this.store = store;
    }

    /**
     * 最近成功消费的消息（不含故意失败的）。
     *
     * @return queue / exchange / items
     */
    @GetMapping("/recent")
    public Map<String, Object> recent() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("queue", DemoRabbitNames.QUEUE);
        body.put("exchange", DemoRabbitNames.EXCHANGE);
        body.put("routingKey", DemoRabbitNames.ROUTING_KEY);
        body.put("items", store.recent());
        return body;
    }
}
