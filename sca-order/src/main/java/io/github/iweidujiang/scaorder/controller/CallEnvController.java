package io.github.iweidujiang.scaorder.controller;

import io.github.iweidujiang.scaorder.feign.ProductFeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 只打开发环境：订单调用商品，两者都是 dev，不经过用户服务。
 *
 * @author 苏渡苇
 * @since 2026-12-10
 */
@RestController
public class CallEnvController {

    private final ProductFeignClient productFeignClient;

    public CallEnvController(ProductFeignClient productFeignClient) {
        this.productFeignClient = productFeignClient;
    }

    /**
     * 造一条只含 dev 的链路，供控制台切换环境时对照。
     *
     * @return 环境、服务和商品价格
     */
    @GetMapping("/call-env-dev")
    public Map<String, Object> callEnvDev() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("env", "dev");
        body.put("service", "sca-order");
        body.put("called", "sca-product");
        body.put("price", productFeignClient.getPrice(1L));
        return body;
    }
}
