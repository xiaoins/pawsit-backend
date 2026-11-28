package com.pawsit.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI pawsitOpenApi() {
        String schemeName = "BearerAuth";
        SecurityScheme scheme = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("登录接口返回的 token，填写时无需再加 Bearer 前缀");
        return new OpenAPI()
                .info(new Info()
                        .title("PawSit 社区宠物寄养与上门喂养预约平台 API")
                        .version("1.0.0")
                        .description("""
                                多角色（宠物主人 / 服务人员 / 管理员）社区宠物服务平台后端接口。

                                - 认证方式：登录后获取 JWT，在右上角 Authorize 中填入 token
                                - 统一响应：{ code, message, data, timestamp }，code=200 表示成功
                                - 业务异常返回 HTTP 200 + code=1000，鉴权失败返回 401/403
                                """)
                        .contact(new Contact().name("PawSit Team")))
                .servers(List.of(new Server().url("http://localhost:8080").description("本地开发环境")))
                .components(new Components().addSecuritySchemes(schemeName, scheme))
                .addSecurityItem(new SecurityRequirement().addList(schemeName));
    }
}
