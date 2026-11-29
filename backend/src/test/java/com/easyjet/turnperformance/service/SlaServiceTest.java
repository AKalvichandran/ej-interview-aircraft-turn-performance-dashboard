package com.easyjet.turnperformance.service;

import com.easyjet.turnperformance.domain.AirportSla;
import com.easyjet.turnperformance.repository.AirportSlaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SlaServiceTest {

    @Mock
    private AirportSlaRepository airportSlaRepository;

    @InjectMocks
    private SlaService slaService;

    @Test
    void getAllReturnsAirportSlasFromRepository() {
        List<AirportSla> expected = List.of(
                new AirportSla("LGW", 40),
                new AirportSla("LTN", 35));
        when(airportSlaRepository.getAllAirportSlas()).thenReturn(expected);

        List<AirportSla> actual = slaService.getAll();

        assertEquals(expected, actual);
        verify(airportSlaRepository).getAllAirportSlas();
    }
}
