package cn.iocoder.yudao.module.mobile.util;

/**
 * Server-side masking for fields the phone must never see in full.
 * 服务端掩码：手机端不应看到完整值的字段。
 */
public final class MobileMaskUtils {

    private MobileMaskUtils() {
    }

    public static String maskMobile(String mobile) {
        if (mobile == null || mobile.isEmpty()) {
            return mobile;
        }
        int length = mobile.length();
        if (length <= 4) {
            return "****";
        }
        int prefix = length >= 8 ? 3 : 1;
        int suffix = length >= 8 ? 4 : 1;
        if (prefix + suffix >= length) {
            return "****";
        }
        return mobile.substring(0, prefix) + "****" + mobile.substring(length - suffix);
    }

}
