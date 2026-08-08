package com.smartpatrol.shared.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI 3 / Swagger 配置
 *
 * 启用后可通过以下地址访问 API 文档：
 * - Swagger UI: /swagger-ui.html
 * - OpenAPI JSON: /v3/api-docs
 * - OpenAPI YAML: /v3/api-docs.yaml
 *
 * @author Smart Patrol UAV Contributors
 */
@Configuration
public class OpenApiConfig {

    @Value("${server.port:8080}")
    private int serverPort;

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("智巡低空巡查平台 API")
                        .description("Smart Patrol UAV - Low-Altitude Inspection Platform REST API Documentation\n\n" +
                                "这是一个面向 DJI 生态的低空巡查平台 API，涵盖设备管理、航线规划、" +
                                "任务调度、实时监控、媒体管理等核心能力。\n\n" +
                                "## 认证说明\n" +
                                "- 本 API 使用 Sa-Token 进行认证\n" +
                                "- 请求头: `Authorization: Bearer <token>`\n" +
                                "- 登录接口: `POST /api/auth/login`")
                        .version("0.1.0")
                        .contact(new Contact()
                                .name("Smart Patrol UAV Team")
                                .email("contact@smartpatrol.example.com")
                                .url("https://github.com/yuanqingsong2024/smart-patrol-uav"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:" + serverPort)
                                .description("本地开发环境"),
                        new Server()
                                .url("/")
                                .description("生产环境（相对路径）")
                ));
    }
}
