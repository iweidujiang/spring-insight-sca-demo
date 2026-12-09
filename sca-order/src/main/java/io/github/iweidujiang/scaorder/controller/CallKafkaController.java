package io.github.iweidujiang.scaorder.controller;

import io.github.iweidujiang.scaorder.feign.UserFeignClient;
import io.github.iweidujiang.scaorder.kafka.DemoKafkaNames;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Kafka 造数入口（根路径），经网关可直接打 {@code /call-kafka-*}。
 * <p>
 * order 生产 → user {@code @KafkaListener} 消费；需两边开启 Kafka 追踪。
 * </p>
 *
 * @author 苏渡苇
 * @since 2026-12-09
 */
@RestController
public class CallKafkaController {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final UserFeignClient userFeignClient;

    /**
     * @param kafkaTemplate   生产模板
     * @param userFeignClient 查询 user 最近消费
     */
    public CallKafkaController(KafkaTemplate<String, String> kafkaTemplate, UserFeignClient userFeignClient) {
        this.kafkaTemplate = kafkaTemplate;
        this.userFeignClient = userFeignClient;
    }

    /**
     * 仅生产：在当前请求里发一条消息。
     *
     * @param body 消息体；默认自动生成
     * @return 投递摘要
     */
    @GetMapping("/call-kafka-publish")
    public Map<String, Object> publish(@RequestParam(value = "body", required = false) String body) {
        String payload = body != null && !body.isBlank()
                ? body.trim()
                : "msg-" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> out = base(payload);
        String error = send(payload);
        out.put("ok", error == null);
        if (error != null) {
            out.put("error", error);
        }
        out.put("hint", error == null
                ? "约 1～2 秒后看控制台同 Trace 的消费调用；或 GET /user/kafka/recent"
                : "发送失败；检查 Kafka 是否已启动");
        return out;
    }

    /**
     * 生产后轮询 user 最近消费，确认消费端已处理。
     *
     * @param body   消息体
     * @param waitMs 最长等待毫秒
     * @return 投递与消费结果
     */
    @GetMapping("/call-kafka-roundtrip")
    public Map<String, Object> roundtrip(
            @RequestParam(value = "body", required = false) String body,
            @RequestParam(value = "waitMs", defaultValue = "3000") long waitMs) {
        String id = UUID.randomUUID().toString().substring(0, 8);
        String payload = (body != null && !body.isBlank() ? body.trim() : "hello") + "#" + id;
        Map<String, Object> out = base(payload);
        String error = send(payload);
        if (error != null) {
            out.put("ok", false);
            out.put("consumed", false);
            out.put("error", error);
            out.put("hint", "发送失败；检查 Kafka 是否已启动");
            return out;
        }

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
            recent = userFeignClient.kafkaRecent();
            if (recentContains(recent, payload)) {
                consumed = true;
                break;
            }
        }
        out.put("ok", consumed);
        out.put("consumed", consumed);
        out.put("recent", recent);
        out.put("hint", consumed
                ? "控制台打开该请求的链路：应含订单服务的生产调用与用户服务的消费调用，编号相同"
                : "未在 waitMs 内看到消费；检查 Kafka 与用户服务监听");
        return out;
    }

    /**
     * 生产一条会令消费端抛错的消息。
     *
     * @return 投递摘要
     */
    @GetMapping("/call-kafka-error")
    public Map<String, Object> publishError() {
        String payload = DemoKafkaNames.FAIL_PREFIX + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Object> out = base(payload);
        String error = send(payload);
        out.put("ok", error == null);
        if (error != null) {
            out.put("error", error);
        }
        out.put("hint", "用户服务监听会抛错；控制台消费调用应为错误");
        return out;
    }

    private Map<String, Object> base(String payload) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("topic", DemoKafkaNames.TOPIC);
        out.put("group", DemoKafkaNames.GROUP);
        out.put("payload", payload);
        return out;
    }

    /**
     * @param payload 消息体
     * @return 失败原因；成功时为空
     */
    private String send(String payload) {
        try {
            kafkaTemplate.send(DemoKafkaNames.TOPIC, payload).get(5, TimeUnit.SECONDS);
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return e.getMessage();
        } catch (Exception e) {
            return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        }
    }

    private static boolean recentContains(Object recent, String payload) {
        if (!(recent instanceof Map<?, ?> map)) {
            return false;
        }
        Object items = map.get("items");
        if (!(items instanceof List<?> list)) {
            return false;
        }
        for (Object item : list) {
            if (item instanceof Map<?, ?> row && payload.equals(row.get("payload"))) {
                return true;
            }
        }
        return false;
    }
}
