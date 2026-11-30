package fi.minidemo.planner.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PlanningControllerIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void optimizeEndpointReturnsProposal() throws Exception {
        mockMvc.perform(post("/api/optimize"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shifts").isArray())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void employeeAvailabilityCanBeConfirmed() throws Exception {
        String body = """
                {"availabilities":[{"date":"2026-12-07","startTime":"06:00:00","endTime":"22:00:00","blocked":false}],"preferences":[]}
                """;
        mockMvc.perform(put("/api/employees/emp-7/availability")
                        .contentType("application/json").content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availabilityConfirmed").value(true));
    }

    @Test
    void publishedShiftEndpointsReturnEmployeeShifts() throws Exception {
        mockMvc.perform(post("/api/optimize")).andExpect(status().isOk());
        mockMvc.perform(post("/api/publish")).andExpect(status().isOk());
        mockMvc.perform(get("/api/shifts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
