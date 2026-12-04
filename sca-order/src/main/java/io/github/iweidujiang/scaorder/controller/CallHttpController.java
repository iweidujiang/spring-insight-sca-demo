package io.github.iweidujiang.scaorder.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * HTTP 成功 / 失败造数入口（根路径），经网关可打 {@code /call-http-*}。
 * <p>
 * 用于抬高 / 压低 {@code sca-order} 错误率，便于联调 insight-server 告警历史
 * （触发、恢复、冷却结束）。
 * </p>
 *
 * @author 苏渡苇
 * @since 2026-12-04
 */
@RestController
public class CallHttpController {

    /**
     * 故意失败：返回 500，上报 ERROR Span。
     *
     * @param reason 可选失败原因（写入响应文案）
     * @return 不会正常返回
     */
    @GetMapping("/call-http-error")
    public Map<String, Object> callHttpError(
            @RequestParam(value = "reason", defaultValue = "demo-alert") String reason) {
        throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "demo http error: " + reason);
    }

    /**
     * 故意成功：用于恢复阶段稀释错误率，或确认链路仍可用。
     *
     * @return 成功标记
     */
    @GetMapping("/call-http-ok")
    public Map<String, Object> callHttpOk() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("service", "sca-order");
        body.put("ok", true);
        body.put("hint", "成功请求；停打 /call-http-error 后可用于观察告警恢复");
        return body;
    }
}
