package br.gov.sifap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Ponto de entrada único do monolito SIFAP 2.0.
 * Constitution §II — 1 deploy só. Cada bounded context é um Maven module agregado aqui.
 */
@SpringBootApplication
public class SifapApplication {

    public static void main(String[] args) {
        SpringApplication.run(SifapApplication.class, args);
    }
}
