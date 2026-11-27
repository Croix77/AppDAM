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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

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
    void createsAndListsSubmission() throws Exception {
        Work work = new Work();
        work.setTeacherId(2L);
        work.setCourse("2° Básico A");
        work.setSubject("Lenguaje");
        work.setTitle("Trabajo para entrega");
        work.setInstructions("Responde la pregunta.");
        work.setDueDate(LocalDate.now().plusDays(3));
        work.setEtiqueta("test");
        work = works.save(work);

        String body = """
                {
                  "workId": %d,
                  "studentId": 3,
                  "response": "Mi respuesta de prueba",
                  "gradeTenths": 65,
                  "feedback": "Buen trabajo",
                  "published": true
                }
                """.formatted(work.getId());

        MvcResult created = mvc.perform(post("/api/submissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workId").value(work.getId()))
                .andExpect(jsonPath("$.published").value(true))
                .andReturn();

        Number id = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

        mvc.perform(get("/api/submissions").param("workId", work.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(3));

        String updated = body.replace("Mi respuesta de prueba", "Respuesta corregida");
        mvc.perform(put("/api/submissions/{id}", id.longValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updated))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response").value("Respuesta corregida"));
    }
}
