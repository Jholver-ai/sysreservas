package com.maxsport.reservas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Clase principal de arranque del sistema MaxSport.
 *
 * @SpringBootApplication combina tres anotaciones:
 *   - @Configuration       → esta clase puede definir beans de Spring
 *   - @EnableAutoConfiguration → Spring Boot configura automáticamente los
 *                               componentes según las dependencias en el classpath
 *   - @ComponentScan       → escanea todos los paquetes bajo com.maxsport.reservas
 *
 * Al ejecutar main(), SpringApplication.run() arranca:
 *   1. El contenedor IoC (ApplicationContext)
 *   2. El servidor Tomcat embebido en el puerto configurado
 *   3. La conexión al datasource (MySQL)
 *   4. Spring Security
 */
@SpringBootApplication
public class ReservaCanchasApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReservaCanchasApplication.class, args);
    }
}
