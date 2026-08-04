package com.starsea;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 星海纪元后端入口。
 *
 * <p>领域状态始终由服务端进程创建和结算；前端仅提交 command 并订阅事件。</p>
 */
@SpringBootApplication
@EnableScheduling
public class StarseaApplication {

    /**
     * 启动 Spring Boot 容器。
     *
     * @param args 由运行环境传入的启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(StarseaApplication.class, args);
    }
}
