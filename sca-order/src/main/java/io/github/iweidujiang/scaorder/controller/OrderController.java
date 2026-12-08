package io.github.iweidujiang.scaorder.controller;

import io.github.iweidujiang.scaorder.feign.ProductFeignClient;
import io.github.iweidujiang.scaorder.feign.UserFeignClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * ┌───────────────────────────────────────────────
 * │ 📦 订单管理
 * │
 * │ 👤 作者：苏渡苇
 * │ 🔗 微信公众号：苏渡苇
 * │ 💻 GitHub：https://github.com/iweidujiang
 * │ 📅 @since：2026/1/18
 * └───────────────────────────────────────────────
 */
@Slf4j
@RestController
@RequestMapping("/order")
public class OrderController {

    @Autowired
    private UserFeignClient userFeignClient;

    @Autowired
    private ProductFeignClient productFeignClient;

    @Autowired
    private RestTemplate loadBalancedRestTemplate;

    @Autowired
    private RestClient restClient;

    @Autowired
    private OkHttpClient okHttpClient;

    @Autowired
    private HttpClient jdkHttpClient;

    /** RestClient 造数直连基址（默认本机 product 端口） */
    @Value("${demo.product-base-url:http://127.0.0.1:18082}")
    private String productBaseUrl;

    @GetMapping("/create")
    public String createOrder(@RequestParam("userId") Long userId, @RequestParam("productId") Long productId) {
        log.info("创建订单参数，userId={}, productId={}", userId, productId);
        // 商品服务-获取价格
        BigDecimal price = productFeignClient.getPrice(productId);
        log.info("获得 price={}", price);
        // 用户服务-查询当前积分，增加积分
        Integer currentScore = userFeignClient.getScore(userId);
        log.info("获得 currentScore={}", currentScore);
        // 增加积分
        Integer addScore = price.intValue();
        Integer finalScore = userFeignClient.addScore(userId, currentScore, addScore);
        log.info("下单成功，用户 id={} 最终积分：{}", userId, finalScore);
        return "下单成功，用户 id=" + userId + " 最终积分：" + finalScore;
    }

    /**
     * RestTemplate CLIENT 造数：{@code remoteService=sca-product}（LoadBalancer host）。
     *
     * @param productId 商品 ID
     * @return 价格
     */
    @GetMapping("/ping-rt")
    public String pingRestTemplate(@RequestParam(value = "productId", defaultValue = "1") Long productId) {
        BigDecimal price = loadBalancedRestTemplate.getForObject(
                "http://sca-product/product/price/{id}", BigDecimal.class, productId);
        return "rt-price=" + price;
    }

    /**
     * RestClient CLIENT 造数：直连 URL，{@code remoteService} 为 host（如 127.0.0.1）。
     *
     * @param productId 商品 ID
     * @return 价格
     */
    @GetMapping("/ping-rc")
    public String pingRestClient(@RequestParam(value = "productId", defaultValue = "1") Long productId) {
        BigDecimal price = restClient.get()
                .uri(productBaseUrl + "/product/price/{id}", productId)
                .retrieve()
                .body(BigDecimal.class);
        return "rc-price=" + price;
    }

    /**
     * OkHttp 出站造数：直连商品服务，链路里应有客户端调用。
     *
     * @param productId 商品 ID
     * @return 状态与响应体
     * @throws IOException 调用失败
     */
    @GetMapping("/ping-okhttp")
    public String pingOkHttp(@RequestParam(value = "productId", defaultValue = "1") Long productId) throws IOException {
        Request request = new Request.Builder()
                .url(productBaseUrl + "/product/price/" + productId)
                .build();
        try (Response response = okHttpClient.newCall(request).execute()) {
            String body = response.body() != null ? response.body().string() : "";
            return "okhttp-price=" + body + ",status=" + response.code();
        }
    }

    /**
     * JDK HttpClient 出站造数：直连商品服务，链路里应有客户端调用。
     *
     * @param productId 商品 ID
     * @return 状态与响应体
     * @throws IOException          调用失败
     * @throws InterruptedException 调用被中断
     */
    @GetMapping("/ping-jdkhttp")
    public String pingJdkHttp(@RequestParam(value = "productId", defaultValue = "1") Long productId)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(productBaseUrl + "/product/price/" + productId))
                .GET()
                .build();
        HttpResponse<String> response = jdkHttpClient.send(request, HttpResponse.BodyHandlers.ofString());
        return "jdkhttp-price=" + response.body() + ",status=" + response.statusCode();
    }

    /**
     * 跨服务 JDBC 慢查询：order → Feign → user H2；瀑布应含 JDBC CLIENT。
     */
    @GetMapping("/jdbc-slow")
    public String jdbcSlow(@RequestParam(value = "ms", defaultValue = "600") long ms) {
        return "order-jdbc-slow: " + userFeignClient.jdbcSlow(ms);
    }

    /**
     * 跨服务 JDBC 错误造数。
     */
    @GetMapping("/jdbc-error")
    public String jdbcError() {
        return "order-jdbc-error: " + userFeignClient.jdbcError();
    }

    /**
     * 跨服务快查询：默认阈值下 user 侧不应出现 JDBC Span。
     */
    @GetMapping("/jdbc-fast")
    public String jdbcFast() {
        return "order-jdbc-fast: " + userFeignClient.jdbcFast();
    }

    /**
     * 跨服务 MyBatis 慢查询：瀑布中的 SQL 应带 Mapper 方法名。
     */
    @GetMapping("/jdbc-mapper")
    public String jdbcMapper(@RequestParam(value = "ms", defaultValue = "600") long ms) {
        return "order-jdbc-mapper: " + userFeignClient.jdbcMapper(ms);
    }

    /**
     * 跨服务 Redis 多命令造数：order → Feign → user Redis。
     */
    @GetMapping("/redis-mix")
    public String redisMix(@RequestParam(value = "key", defaultValue = "mix") String key) {
        return "order-redis-mix: " + userFeignClient.redisMix(key);
    }

    /**
     * 跨服务 Redis GET。
     */
    @GetMapping("/redis-get")
    public String redisGet(@RequestParam(value = "key", defaultValue = "item") String key) {
        return "order-redis-get: " + userFeignClient.redisGet(key);
    }

    /**
     * 跨服务 Redis SET。
     */
    @GetMapping("/redis-set")
    public String redisSet(
            @RequestParam(value = "key", defaultValue = "item") String key,
            @RequestParam(value = "value", defaultValue = "demo") String value) {
        return "order-redis-set: " + userFeignClient.redisSet(key, value);
    }

    /**
     * 跨服务 Redis HGET。
     */
    @GetMapping("/redis-hget")
    public String redisHget(@RequestParam(value = "key", defaultValue = "cart") String key) {
        return "order-redis-hget: " + userFeignClient.redisHget(key);
    }

    /**
     * 跨服务 Redis 错误造数（WRONGTYPE）。
     */
    @GetMapping("/redis-error")
    public String redisError(@RequestParam(value = "key", defaultValue = "wrongtype") String key) {
        return "order-redis-error: " + userFeignClient.redisError(key);
    }

}
