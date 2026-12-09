package com.entrelinhas.shared.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

	@Bean
	OpenAPI entrelinhasOpenApi() {
		return new OpenAPI().info(new Info()
			.title("Entrelinhas API")
			.description("Bookshelf with community-voted links between books")
			.version("v1"));
	}

}
