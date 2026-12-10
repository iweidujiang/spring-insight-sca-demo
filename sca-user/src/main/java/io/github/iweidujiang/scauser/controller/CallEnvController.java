package io.github.iweidujiang.scauser.controller;

import io.github.iweidujiang.scauser.feign.LoyaltyFeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 只打生产环境：用户调用积分，两者都是 prod，不经过订单服务。
 *
 * @author 苏渡苇
 * @since 2026-12-10
 */
@RestController
public class CallEnvController {

    private final LoyaltyFeignClient loyaltyFeignClient;

    public CallEnvController(LoyaltyFeignClient loyaltyFeignClient) {
        this.loyaltyFeignClient = loyaltyFeignClient;
    }

    /**
     * 造一条只含 prod 的链路，供控制台切换环境时对照。
     *
     * @return 环境、服务和积分
     */
    @GetMapping("/call-env-prod")
    public Map<String, Object> callEnvProd() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("env", "prod");
        body.put("service", "sca-user");
        body.put("called", "sca-loyalty");
        body.put("score", loyaltyFeignClient.getScore(1L));
        return body;
    }
}
