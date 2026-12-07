package cn.iocoder.yudao.module.infra.framework.file.core.client.db;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link DBFileClient} 的单元测试类
 *
 * @author 芋道源码
 */
public class DBFileClientTest {

    @Test
    public void testPresignGetUrl_returnUrlUnchanged() {
        // 准备参数
        DBFileClientConfig config = new DBFileClientConfig();
        config.setDomain("http://127.0.0.1:48171");
        DBFileClient client = new DBFileClient(4L, config);
        String url = "http://127.0.0.1:48171/admin-api/infra/file/4/get/attachment.txt";

        // 调用
        String result = client.presignGetUrl(url, 300);

        // 断言：数据库存储不需要签名，原样返回
        assertEquals(url, result);
    }

    @Test
    public void testPresignGetUrl_nullExpirationStillReturnsUrl() {
        // 准备参数
        DBFileClientConfig config = new DBFileClientConfig();
        config.setDomain("https://files.example.com");
        DBFileClient client = new DBFileClient(9L, config);
        String url = "https://files.example.com/admin-api/infra/file/9/get/a/b.pdf";

        // 调用
        String result = client.presignGetUrl(url, null);

        // 断言
        assertEquals(url, result);
    }

}
