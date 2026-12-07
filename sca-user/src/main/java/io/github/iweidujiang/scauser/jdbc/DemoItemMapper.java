package io.github.iweidujiang.scauser.jdbc;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 商品表查询。语句名会出现在 SQL 链路标签上。
 *
 * @author 苏渡苇
 * @since 2026-12-07
 */
@Mapper
public interface DemoItemMapper {

    /**
     * 查全部商品，并在同一条 SQL 里休眠，使默认慢阈值下也会上报。
     *
     * @param waitMs 休眠毫秒
     * @return 商品行
     */
    @Select("""
            SELECT i.id, i.name, i.stock
            FROM demo_item i
            CROSS JOIN (SELECT SLEEP_MS_INT(#{waitMs}) AS slept) s
            ORDER BY i.id
            """)
    List<Map<String, Object>> findAllSlow(@Param("waitMs") int waitMs);
}
