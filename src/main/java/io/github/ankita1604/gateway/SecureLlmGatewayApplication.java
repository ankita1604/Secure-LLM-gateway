package io.github.ankita1604.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SecureLlmGatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(SecureLlmGatewayApplication.class, args);
	}

}
