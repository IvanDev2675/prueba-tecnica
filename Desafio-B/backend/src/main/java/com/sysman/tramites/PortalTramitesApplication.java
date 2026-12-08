package com.sysman.tramites;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PortalTramitesApplication {

	public static void main(String[] args) {
		SpringApplication.run(PortalTramitesApplication.class, args);
	}

}