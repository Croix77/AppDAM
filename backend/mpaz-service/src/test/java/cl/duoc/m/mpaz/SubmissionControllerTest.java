package cl.duoc.m.mpaz;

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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static cl.duoc.m.mpaz.TestAccounts.LUNA;
import static cl.duoc.m.mpaz.TestAccounts.MATEO;
import static cl.duoc.m.mpaz.TestAccounts.SOL;
import static cl.duoc.m.mpaz.TestAccounts.TEACHER;
import static org.hamcrest.Matchers.contains;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SubmissionControllerTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private WorkRepository works;

    @Test
    void studentSubmitsAndTeacherPublishesFeedbackWithoutChangingResponse() throws Exception {
        Long work = workDue(LocalDate.now().plusDays(3)).getId();
        String body = submissionPayload(work, 3L);
        MvcResult created = mvc.perform(post("/api/submissions")
                        .header(AUTHORIZATION, SOL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.workId").value(work))
                .andExpect(jsonPath("$.published").value(false))
                .andReturn();

        Number id = JsonPath.read(created.getResponse().getContentAsString(), "$.id");
        String review = """
                {
                  "workId": %d,
                  "studentId": 3,
                  "response": "El texto original no se cambia",
                  "gradeTenths": 65,
                  "feedback": "Buen trabajo",
                  "published": false
                }
                """.formatted(work);

        mvc.perform(put("/api/submissions/{id}", id.longValue())
                        .header(AUTHORIZATION, TEACHER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(review))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response").value("Mi respuesta de prueba"))
                .andExpect(jsonPath("$.gradeTenths").value(65));

        mvc.perform(get("/api/submissions").header(AUTHORIZATION, SOL).param("workId", work.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].gradeTenths").doesNotExist())
                .andExpect(jsonPath("$[0].feedback").value(""));
        mvc.perform(get("/api/submissions").header(AUTHORIZATION, LUNA).param("workId", work.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        String published = review.replace("false", "true");
        mvc.perform(put("/api/submissions/{id}", id.longValue())
                        .header(AUTHORIZATION, SOL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(published))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/submissions/{id}", id.longValue())
                        .header(AUTHORIZATION, TEACHER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(published))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(true));
        mvc.perform(get("/api/submissions").header(AUTHORIZATION, SOL).param("workId", work.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].gradeTenths").value(65))
                .andExpect(jsonPath("$[0].feedback").value("Buen trabajo"));

        mvc.perform(put("/api/submissions/{id}", id.longValue())
                        .header(AUTHORIZATION, TEACHER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(review))
                .andExpect(status().isConflict());
    }

    @Test
    void refusesDuplicatesAndDeliveriesOutsideCourseOrDeadline() throws Exception {
        LocalDate date = LocalDate.now();
        Long today = workDue(date).getId();
        Long late = workDue(date.minusDays(1)).getId();

        mvc.perform(get("/api/works/{id}", today).header(AUTHORIZATION, SOL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canSubmit").value(true))
                .andExpect(jsonPath("$.submissionBlockReason").doesNotExist());
        mvc.perform(get("/api/works/{id}", late).header(AUTHORIZATION, SOL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canSubmit").value(false))
                .andExpect(jsonPath("$.submissionBlockReason").value("El plazo de entrega terminó"));

        trySubmit(SOL, submissionPayload(today, 3L), 201);

        mvc.perform(get("/api/works").header(AUTHORIZATION, SOL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == %d)].canSubmit".formatted(today)).value(contains(false)))
                .andExpect(jsonPath("$[?(@.id == %d)].submissionBlockReason".formatted(today))
                        .value(contains("Este trabajo ya fue entregado")));
        mvc.perform(get("/api/works/{id}", today).header(AUTHORIZATION, LUNA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canSubmit").value(true));
        mvc.perform(get("/api/works/{id}", today).header(AUTHORIZATION, TEACHER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canSubmit").value(false))
                .andExpect(jsonPath("$.submissionBlockReason").doesNotExist());

        trySubmit(SOL, submissionPayload(today, 3L), 409)
                .andExpect(jsonPath("$.message").value("Este trabajo ya fue entregado"));
        trySubmit(SOL, submissionPayload(today, 4L), 403);
        trySubmit(MATEO, submissionPayload(today, 5L), 404);
        trySubmit(SOL, submissionPayload(late, 3L), 409)
                .andExpect(jsonPath("$.message").value("El plazo de entrega terminó"));
    }

    private ResultActions trySubmit(String credentials, String body, int expectedStatus) throws Exception {
        return mvc.perform(post("/api/submissions")
                        .header(AUTHORIZATION, credentials)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is(expectedStatus));
    }

    private static String submissionPayload(Long workId, Long studentId) {
        return """
                {"workId": %d, "studentId": %d, "response": "Mi respuesta de prueba"}
                """.formatted(workId, studentId);
    }

    private Work workDue(LocalDate dueDate) {
        Work work = new Work();
        work.setTeacherId(2L);
        work.setCourse("2.º Básico A");
        work.setSubject("Lenguaje");
        work.setTitle("Trabajo para entrega");
        work.setInstructions("Responde la pregunta.");
        work.setDueDate(dueDate);
        work.setEtiqueta("test");
        return works.save(work);
    }
}
