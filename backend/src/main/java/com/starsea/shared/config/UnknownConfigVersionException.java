package com.starsea.shared.config;

/** 请求引用不存在或未启用的配置版本，服务端必须拒绝结算。 */
public class UnknownConfigVersionException extends RuntimeException {
    public UnknownConfigVersionException(String versionCode) {
        super("configuration version is missing or inactive: " + versionCode);
    }
}
