package com.easyjet.turnperformance.api;

import com.easyjet.turnperformance.api.dto.AirportSummaryDto;
import com.easyjet.turnperformance.api.dto.AirportsPerformanceResponse;
import com.easyjet.turnperformance.api.dto.DailyPerformanceDto;
import com.easyjet.turnperformance.api.exception.GlobalExceptionHandler;
import com.easyjet.turnperformance.api.exception.InvalidDateRangeException;
import com.easyjet.turnperformance.service.SlaService;
import com.easyjet.turnperformance.service.TurnQueryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AirportController.class)
@Import(GlobalExceptionHandler.class)
class AirportsPerformanceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SlaService slaService;

    @MockitoBean
    private TurnQueryService turnQueryService;

    @Test
    void getAirportsPerformanceReturnsContractShape() throws Exception {
        AirportsPerformanceResponse expected = new AirportsPerformanceResponse(
                "2026-08-03",
                "2026-08-09",
                List.of(new AirportSummaryDto(
                        "LGW",
                        2,
                        40.0,
                        1,
                        1,
                        50.0,
                        List.of(new DailyPerformanceDto("2026-08-03", 2, 40.0, 50.0)))));

        when(turnQueryService.getAirportsPerformance("2026-08-03", "2026-08-09")).thenReturn(expected);

        String body = mockMvc.perform(get("/api/airports/performance")
                        .param("from", "2026-08-03")
                        .param("to", "2026-08-09"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        AirportsPerformanceResponse actual = objectMapper.readValue(body, AirportsPerformanceResponse.class);
        assertEquals(expected, actual);
    }

    @Test
    void getAirportsPerformanceReturnsBadRequestForInvalidDate() throws Exception {
        when(turnQueryService.getAirportsPerformance("bad", "2026-08-09"))
                .thenThrow(new InvalidDateRangeException(
                        "Query parameter 'from' must be a date in YYYY-MM-DD format"));

        mockMvc.perform(get("/api/airports/performance")
                        .param("from", "bad")
                        .param("to", "2026-08-09"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAirportsPerformanceReturnsBadRequestWhenFromMissing() throws Exception {
        mockMvc.perform(get("/api/airports/performance").param("to", "2026-08-09"))
                .andExpect(status().isBadRequest());
    }
}
