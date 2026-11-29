package com.easyjet.turnperformance;

import com.easyjet.turnperformance.repository.AirportSlaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DataInitializerTest {

    @Mock
    private AirportSlaRepository airportSlaRepository;

    @InjectMocks
    private DataInitializer dataInitializer;

    @Test
    void runLoadsAirportSlasIntoRepository() {
        when(airportSlaRepository.getAllAirportSlas()).thenReturn(List.of());

        dataInitializer.run(new DefaultApplicationArguments());

        verify(airportSlaRepository).load();
        verify(airportSlaRepository).getAllAirportSlas();
    }
}
