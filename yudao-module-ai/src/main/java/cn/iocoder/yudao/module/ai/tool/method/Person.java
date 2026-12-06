package cn.iocoder.yudao.module.ai.tool.method;

/**
 * Represents a person with basic information.
 * This is an immutable record.
 *
 * 来自 Spring AI 官方文档
 */
public record Person(
        int id,
        String firstName,
        String lastName,
        String email,
        String sex,
        String ipAddress,
        String jobTitle,
        int age
) {
}