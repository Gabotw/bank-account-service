package com.nttdata.bootcamp.account.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Habilita las tareas programadas (cierre mensual). */
@Configuration
@EnableScheduling
public class SchedulingConfig {}
