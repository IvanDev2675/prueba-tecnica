package com.sysman.tramites.comun;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class ConfiguracionGeneral {

	@Bean
	Clock reloj() {
		return Clock.systemUTC();
	}

}