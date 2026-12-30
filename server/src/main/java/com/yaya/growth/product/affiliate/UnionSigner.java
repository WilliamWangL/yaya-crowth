package com.yaya.growth.product.affiliate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.TreeMap;

/**
 * 联盟开放平台通用签名：京东联盟与多多进宝均为
 * MD5(secret + 按 key 字典序拼接的 k1v1k2v2... + secret) 转大写。
 */
public final class UnionSigner {

    private UnionSigner() {
    }

    public static String sign(String secret, Map<String, String> params) {
        StringBuilder sb = new StringBuilder(secret);
        new TreeMap<>(params).forEach((key, value) -> {
            if (value != null && !value.isEmpty()) {
                sb.append(key).append(value);
            }
        });
        sb.append(secret);
        return md5(sb.toString()).toUpperCase();
    }

    private static String md5(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] bytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                hex.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 不可用", e);
        }
    }
}