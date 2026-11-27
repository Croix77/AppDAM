package cl.duoc.m.mpaz;

import cl.duoc.m.mpaz.config.DataInitializer;
import cl.duoc.m.mpaz.domain.Work;
import cl.duoc.m.mpaz.repo.WorkRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static cl.duoc.m.mpaz.TestAccounts.MATEO;
import static cl.duoc.m.mpaz.TestAccounts.SOL;
import static cl.duoc.m.mpaz.TestAccounts.TEACHER;
import static cl.duoc.m.mpaz.TestAccounts.UTP;
import static cl.duoc.m.mpaz.TestAccounts.basic;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WorkControllerTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private WorkRepository works;

    @Autowired
    private DataInitializer initializer;

    @Test
    void healthRemainsPublicAndWorksRequireValidCredentials() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/api/works"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").isNotEmpty());
        mvc.perform(get("/api/works").header(AUTHORIZATION, basic("docente:otra-clave")))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/works").header(AUTHORIZATION, UTP))
                .andExpect(status().isForbidden());
    }

    @Test
    void teacherCreatesUpdatesAndDeletesAWorkWithoutSubmissions() throws Exception {
        String body = payload(2, "2° Básico B", "Ciencias Naturales", LocalDate.now().plusDays(5));
        MvcResult created = mvc.perform(post("/api/works")
                        .header(AUTHORIZATION, TEACHER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.teacherId").value(2))
                .andExpect(jsonPath("$.course").value("2.º Básico B"))
                .andExpect(jsonPath("$.etiqueta").value("test"))
                .andReturn();

        long id = responseId(created);
        mvc.perform(get("/api/works/{id}", id).header(AUTHORIZATION, MATEO))
                .andExpect(status().isOk());
        mvc.perform(get("/api/works/{id}", id).header(AUTHORIZATION, SOL))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/works").header(AUTHORIZATION, MATEO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$.length()").value(1));

        String updated = body.replace("Trabajo de prueba", "Trabajo actualizado");
        mvc.perform(put("/api/works/{id}", id)
                        .header(AUTHORIZATION, TEACHER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updated))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Trabajo actualizado"));

        mvc.perform(delete("/api/works/{id}", id).header(AUTHORIZATION, MATEO))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/works/{id}", id).header(AUTHORIZATION, TEACHER))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/works/{id}", id).header(AUTHORIZATION, TEACHER))
                .andExpect(status().isNotFound());
    }

    @Test
    void enforcesTeacherIdentityAndValidSubjectAndDate() throws Exception {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        tryCreate(SOL, payload(2, "2.º Básico A", "Lenguaje", tomorrow), 403);
        tryCreate(TEACHER, payload(1, "2.º Básico A", "Lenguaje", tomorrow), 403);
        tryCreate(TEACHER, payload(2, "2.º Básico C", "Lenguaje", tomorrow), 403);
        tryCreate(TEACHER, payload(2, "2.º Básico A", "Otra asignatura", tomorrow), 400);
        tryCreate(TEACHER, payload(2, "2.º Básico A", "Lenguaje", LocalDate.now().minusDays(1)), 400);
    }

    @Test
    void keepsExistingSubmissionWhenWorkCannotBeDeleted() throws Exception {
        Long id = works.findAllByOrderByDueDateAscIdAsc().stream()
                .filter(work -> work.getTitle().startsWith("Reseña"))
                .findFirst().orElseThrow().getId();

        mvc.perform(delete("/api/works/{id}", id).header(AUTHORIZATION, TEACHER))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("El trabajo tiene entregas y no se puede eliminar"));
        mvc.perform(get("/api/works/{id}", id).header(AUTHORIZATION, TEACHER))
                .andExpect(status().isOk());
        mvc.perform(get("/api/submissions").header(AUTHORIZATION, TEACHER).param("workId", id.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(3));
    }

    @Test
    void repairsLegacyWorkKeptUnderWrongTeacherId() throws Exception {
        Work work = new Work();
        work.setTeacherId(1L);
        work.setCourse("2° Básico A");
        work.setSubject("Lenguaje");
        work.setTitle("Trabajo anterior");
        work.setInstructions("Una tarea creada con los datos fijos antiguos.");
        work.setDueDate(LocalDate.now().plusDays(1));
        Long id = works.saveAndFlush(work).getId();

        initializer.run();

        mvc.perform(get("/api/works/{id}", id).header(AUTHORIZATION, TEACHER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teacherId").value(2))
                .andExpect(jsonPath("$.course").value("2.º Básico A"));
    }

    private void tryCreate(String credentials, String body, int expectedStatus) throws Exception {
        mvc.perform(post("/api/works")
                        .header(AUTHORIZATION, credentials)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is(expectedStatus))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    private static String payload(long teacherId, String course, String subject, LocalDate dueDate) {
        return """
                {
                  "teacherId": %d,
                  "course": "%s",
                  "subject": "%s",
                  "title": "Trabajo de prueba",
                  "instructions": "Lee y responde.",
                  "dueDate": "%s",
                  "etiqueta": "test"
                }
                """.formatted(teacherId, course, subject, dueDate);
    }

    private static long responseId(MvcResult result) throws Exception {
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }
}
