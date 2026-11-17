package com.minipedidos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@SpringBootApplication
public class MinipedidosApplication {

	public static void main(String[] args) {
		SpringApplication.run(MinipedidosApplication.class, args);
	}

}
