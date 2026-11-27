package cl.duoc.m.mpaz.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class DemoAccounts {
    public static final String COURSE_A = "2.º Básico A";
    public static final String COURSE_B = "2.º Básico B";

    public enum Role { ESTUDIANTE, DOCENTE, UTP }

    public record Actor(long id, Role role, String course, Long teacherId) {}

    private record DemoLogin(Actor actor, String password) {}

    private static final Map<String, DemoLogin> LOGINS = Map.of(
            "utp", new DemoLogin(new Actor(1, Role.UTP, "", null), "Utp12345"),
            "docente", new DemoLogin(new Actor(2, Role.DOCENTE, "", null), "Profe123"),
            "estudiante", new DemoLogin(new Actor(3, Role.ESTUDIANTE, COURSE_A, 2L), "Aprendo123"),
            "luna", new DemoLogin(new Actor(4, Role.ESTUDIANTE, COURSE_A, 2L), "Aprendo123"),
            "mateo", new DemoLogin(new Actor(5, Role.ESTUDIANTE, COURSE_B, 2L), "Aprendo123")
    );

    private DemoAccounts() {}

    // Estas cuentas coinciden con los datos ficticios que SQLite crea para la demostración.
    public static Actor authenticate(String header) {
        if (header == null || !header.regionMatches(true, 0, "Basic ", 0, 6) || header.length() > 1024) {
            return null;
        }
        try {
            String pair = new String(Base64.getDecoder().decode(header.substring(6)), StandardCharsets.UTF_8);
            int separator = pair.indexOf(':');
            if (separator < 1) {
                return null;
            }
            DemoLogin login = LOGINS.get(pair.substring(0, separator).trim().toLowerCase(Locale.ROOT));
            if (login == null) {
                return null;
            }
            byte[] password = pair.substring(separator + 1).getBytes(StandardCharsets.UTF_8);
            byte[] expected = login.password().getBytes(StandardCharsets.UTF_8);
            return MessageDigest.isEqual(password, expected) ? login.actor() : null;
        } catch (IllegalArgumentException error) {
            return null;
        }
    }

    public static String canonicalCourse(String value) {
        return value.trim().replace("2°", "2.º");
    }

    public static boolean managesCourse(Actor actor, String course) {
        return studentsOf(actor).stream().anyMatch(student -> student.course().equals(canonicalCourse(course)));
    }

    public static boolean managesStudent(Actor actor, long studentId) {
        return studentsOf(actor).stream().anyMatch(student -> student.id() == studentId);
    }

    public static List<Long> studentIds(Actor actor) {
        return studentsOf(actor).stream().map(Actor::id).toList();
    }

    private static List<Actor> studentsOf(Actor teacher) {
        if (teacher.role() != Role.DOCENTE) {
            return List.of();
        }
        return LOGINS.values().stream()
                .map(DemoLogin::actor)
                .filter(actor -> Objects.equals(actor.teacherId(), teacher.id()))
                .toList();
    }
}
