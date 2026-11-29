package io.github.iweidujiang.scaorder.controller;

import io.github.iweidujiang.scaorder.feign.UserFeignClient;
import io.github.iweidujiang.scaorder.rabbit.DemoRabbitNames;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Rabbit 造数入口（根路径），经网关可直接打 {@code /call-rabbit-*}。
 * <p>
 * order 生产 → user {@code @RabbitListener} 消费；需两边开启 {@code rabbit-tracing-enabled}。
 * </p>
 *
 * @author 苏渡苇
 * @since 2026-11-29
 */
@RestController
public class CallRabbitController {

    private final RabbitTemplate rabbitTemplate;
    private final UserFeignClient userFeignClient;

    /**
     * @param rabbitTemplate  生产模板
     * @param userFeignClient 查询 user 最近消费
     */
    public CallRabbitController(RabbitTemplate rabbitTemplate, UserFeignClient userFeignClient) {
        this.rabbitTemplate = rabbitTemplate;
        this.userFeignClient = userFeignClient;
    }

    /**
     * 仅生产：在 HTTP 链路内发一条消息（CLIENT Span + 消息头 traceparent）。
     *
     * @param body 消息体；默认自动生成 id
     * @return 投递摘要
     */
    @GetMapping("/call-rabbit-publish")
    public Map<String, Object> publish(
            @RequestParam(value = "body", required = false) String body) {
        String payload = body != null && !body.isBlank()
                ? body.trim()
                : "msg-" + UUID.randomUUID().toString().substring(0, 8);
        rabbitTemplate.convertAndSend(
                DemoRabbitNames.EXCHANGE, DemoRabbitNames.ROUTING_KEY, payload);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ok", true);
        out.put("exchange", DemoRabbitNames.EXCHANGE);
        out.put("routingKey", DemoRabbitNames.ROUTING_KEY);
        out.put("queue", DemoRabbitNames.QUEUE);
        out.put("payload", payload);
        out.put("hint", "约 1～2 秒后看控制台同 Trace 的 CONSUMER；或 GET /user/rabbit/recent");
        return out;
    }

    /**
     * 生产后轮询 user 最近消费，确认消费端已处理（便于一次验证生产+消费）。
     *
     * @param body    消息体
     * @param waitMs  最长等待毫秒
     * @return 投递与消费结果
     */
    @GetMapping("/call-rabbit-roundtrip")
    public Map<String, Object> roundtrip(
            @RequestParam(value = "body", required = false) String body,
            @RequestParam(value = "waitMs", defaultValue = "3000") long waitMs) {
        String id = UUID.randomUUID().toString().substring(0, 8);
        String payload = (body != null && !body.isBlank() ? body.trim() : "hello") + "#" + id;
        rabbitTemplate.convertAndSend(
                DemoRabbitNames.EXCHANGE, DemoRabbitNames.ROUTING_KEY, payload);

        long deadline = System.currentTimeMillis() + Math.max(500L, Math.min(waitMs, 15_000L));
        boolean consumed = false;
        Object recent = null;
        while (System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(200L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            recent = userFeignClient.rabbitRecent();
            if (recentContains(recent, payload)) {
                consumed = true;
                break;
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ok", consumed);
        out.put("payload", payload);
        out.put("exchange", DemoRabbitNames.EXCHANGE);
        out.put("routingKey", DemoRabbitNames.ROUTING_KEY);
        out.put("consumed", consumed);
        out.put("recent", recent);
        out.put("hint", consumed
                ? "控制台打开该 HTTP Trace：应含 order CLIENT 与 user CONSUMER（同 TraceId）"
                : "未在 waitMs 内看到消费；检查 RabbitMQ 与 sca-user Listener");
        return out;
    }

    /**
     * 生产一条会令消费端抛错的消息（CONSUMER 带 RABBIT_ERROR）。
     *
     * @return 投递摘要
     */
    @GetMapping("/call-rabbit-error")
    public Map<String, Object> publishError() {
        String payload = DemoRabbitNames.FAIL_PREFIX + UUID.randomUUID().toString().substring(0, 8);
        rabbitTemplate.convertAndSend(
                DemoRabbitNames.EXCHANGE, DemoRabbitNames.ROUTING_KEY, payload);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ok", true);
        out.put("payload", payload);
        out.put("hint", "user Listener 会抛错；控制台 CONSUMER 应为 ERROR / RABBIT_ERROR");
        return out;
    }

    @SuppressWarnings("unchecked")
    private static boolean recentContains(Object recent, String payload) {
        if (!(recent instanceof Map<?, ?> map)) {
            return false;
        }
        Object items = map.get("items");
        if (!(items instanceof List<?> list)) {
            return false;
        }
        for (Object item : list) {
            if (item instanceof Map<?, ?> row) {
                Object p = row.get("payload");
                if (payload.equals(p)) {
                    return true;
                }
            }
        }
        return false;
    }
}
