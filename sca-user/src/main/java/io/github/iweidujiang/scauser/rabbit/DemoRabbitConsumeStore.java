package io.github.iweidujiang.scauser.rabbit;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 记录最近消费的 Demo 消息，供造数轮询确认。
 *
 * @author 苏渡苇
 * @since 2026-11-29
 */
@Component
public class DemoRabbitConsumeStore {

    private static final int MAX = 20;

    private final CopyOnWriteArrayList<Map<String, Object>> items = new CopyOnWriteArrayList<>();

    /**
     * 记录一次成功消费。
     *
     * @param payload 消息体
     */
    public void record(String payload) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("payload", payload);
        row.put("at", System.currentTimeMillis());
        items.add(0, row);
        while (items.size() > MAX) {
            items.remove(items.size() - 1);
        }
    }

    /**
     * @return 最近消费列表（新在前）
     */
    public List<Map<String, Object>> recent() {
        return Collections.unmodifiableList(new ArrayList<>(items));
    }
}
