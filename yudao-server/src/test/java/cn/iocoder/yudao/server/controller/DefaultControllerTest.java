package cn.iocoder.yudao.server.controller;

import jakarta.annotation.security.PermitAll;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the 404 fallback controller's surface: every mapping stays under /admin-api and none is anonymous.
 * The removed /test echo printed headers and bodies to the log, so a request's token ended up on disk;
 * this test fails if that route or any other unauthenticated mapping comes back.
 *
 * 守住 404 兜底控制器的面：所有映射都在 /admin-api 之下，且没有一个是匿名放行的。
 * 已删除的 /test 回显会把 header 与 body 打进日志，令牌因此落盘；本测试在该路由或任何匿名映射
 * 被加回来时失败。
 */
class DefaultControllerTest {

    @Test
    void onlyServesAdminApiFallbacks() {
        for (Method method : DefaultController.class.getDeclaredMethods()) {
            RequestMapping mapping = method.getAnnotation(RequestMapping.class);
            if (mapping == null) {
                continue;
            }
            assertFalse(method.isAnnotationPresent(PermitAll.class),
                    method.getName() + " must not be anonymous");
            for (String path : mapping.value()) {
                assertTrue(path.startsWith("/admin-api/"),
                        method.getName() + " maps outside /admin-api: " + path);
            }
        }
    }
}
