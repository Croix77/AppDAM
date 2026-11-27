package cl.duoc.m.mpaz;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

final class TestAccounts {
    static final String TEACHER = basic("docente:Profe123");
    static final String SOL = basic("estudiante:Aprendo123");
    static final String LUNA = basic("luna:Aprendo123");
    static final String MATEO = basic("mateo:Aprendo123");
    static final String UTP = basic("utp:Utp12345");

    private TestAccounts() {}

    static String basic(String credentials) {
        return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }
}
