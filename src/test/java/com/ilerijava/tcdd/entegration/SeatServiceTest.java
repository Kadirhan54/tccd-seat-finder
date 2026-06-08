package com.ilerijava.tcdd.entegration;

import com.ilerijava.tcdd.entegration.DTO.*;
import com.ilerijava.tcdd.entegration.config.RestClientConfig;
import com.ilerijava.tcdd.entegration.service.EmailService;
import com.ilerijava.tcdd.entegration.service.SeatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SeatServiceTest {

    @Mock
    private RestClient restClient;

    @Mock
    private RestClientConfig restClientConfig;

    @Mock
    private EmailService emailService;

    private SeatService seatService;

    @BeforeEach
    void setUp() {
        seatService = spy(new SeatService(restClient, restClientConfig, emailService));
        lenient().when(restClientConfig.getTrainAvailabilityUrl()).thenReturn("http://mock-url");
    }

    private SeferResponseDto buildResponse(String cabinCode, int count) {
        SeferResponseDto.CabinClassDetail detail = new SeferResponseDto.CabinClassDetail(1, "Economy", cabinCode);
        SeferResponseDto.CabinClass cabin = new SeferResponseDto.CabinClass(detail, count);
        SeferResponseDto.AvailableFareInfo fare = new SeferResponseDto.AvailableFareInfo(List.of(cabin));
        LocalDateTime now = LocalDateTime.now();
        SeferResponseDto.TrainSegment segment = new SeferResponseDto.TrainSegment(1, 2, now, now.plusHours(2));
        SeferResponseDto.Train train = new SeferResponseDto.Train(
            1, "001", "Express", "Express", "IC", "L1",
            false, 100, 1, 2,
            List.of(fare), List.of(segment)
        );
        SeferResponseDto.TrainAvailability avail = new SeferResponseDto.TrainAvailability(
            List.of(train), 120, 50.0, false, false
        );
        SeferResponseDto.TrainLeg leg = new SeferResponseDto.TrainLeg(List.of(avail), 1);
        SeferResponseDto dto = new SeferResponseDto();
        dto.setTrainLegs(List.of(leg));
        return dto;
    }

    // TC_05: createPaginatedResponse with empty list → empty PageImpl
    @Test
    void TC_05_createPaginatedResponse_EmptyList() {
        doReturn(new SeferResponseDto()).when(seatService)
            .getSefer(anyInt(), anyString(), anyInt(), anyString(), any());

        LocalDateTime date = LocalDateTime.now();
        Page<TrainSeatsResponseDTO> result = seatService.getAvailableSeatsBetweenDatesPaginated(
            1, "A", 2, "B", date, date, "EKONOMI", PageRequest.of(0, 10)
        );

        assertNotNull(result);
        assertTrue(result.getContent().isEmpty());
        assertEquals(0, result.getTotalElements());
    }

    // TC_06: createPaginatedResponse with offset > list size → empty content
    @Test
    void TC_06_createPaginatedResponse_OffsetBeyondSize() {
        SeferResponseDto response = buildResponse("Y1", 5);
        doReturn(response).when(seatService)
            .getSefer(anyInt(), anyString(), anyInt(), anyString(), any());

        LocalDateTime date = LocalDateTime.now();
        Page<TrainSeatsResponseDTO> result = seatService.getAvailableSeatsBetweenDatesPaginated(
            1, "A", 2, "B", date, date, "EKONOMI", PageRequest.of(5, 10)
        );

        assertNotNull(result);
        // offset clamped to list size, subList is empty; DTO wrapper still present but with empty trains
        assertTrue(result.getContent().get(0).getTrains().isEmpty());
    }

    // TC_07: createPaginatedResponse with offset=0, pageSize=2, 3 trains → wraps first 2 trains
    @Test
    void TC_07_createPaginatedResponse_NormalSlice() {
        SeferResponseDto.CabinClassDetail detail = new SeferResponseDto.CabinClassDetail(1, "Economy", "Y1");
        SeferResponseDto.CabinClass cabin = new SeferResponseDto.CabinClass(detail, 2);
        SeferResponseDto.AvailableFareInfo fare = new SeferResponseDto.AvailableFareInfo(List.of(cabin));
        LocalDateTime now = LocalDateTime.now();
        SeferResponseDto.TrainSegment seg = new SeferResponseDto.TrainSegment(1, 2, now, now.plusHours(2));

        List<SeferResponseDto.Train> trains = List.of(
            new SeferResponseDto.Train(1, "001", "T1", "Train1", "IC", "L1", false, 1, 1, 2, List.of(fare), List.of(seg)),
            new SeferResponseDto.Train(2, "002", "T2", "Train2", "IC", "L1", false, 2, 1, 2, List.of(fare), List.of(seg)),
            new SeferResponseDto.Train(3, "003", "T3", "Train3", "IC", "L1", false, 3, 1, 2, List.of(fare), List.of(seg))
        );
        SeferResponseDto.TrainAvailability avail = new SeferResponseDto.TrainAvailability(trains, 120, 50.0, false, false);
        SeferResponseDto.TrainLeg leg = new SeferResponseDto.TrainLeg(List.of(avail), 3);
        SeferResponseDto response = new SeferResponseDto();
        response.setTrainLegs(List.of(leg));

        doReturn(response).when(seatService)
            .getSefer(anyInt(), anyString(), anyInt(), anyString(), any());

        LocalDateTime date = LocalDateTime.now();
        Page<TrainSeatsResponseDTO> result = seatService.getAvailableSeatsBetweenDatesPaginated(
            1, "A", 2, "B", date, date, "EKONOMI", PageRequest.of(0, 2)
        );

        assertEquals(3, result.getTotalElements());
        assertEquals(1, result.getContent().size());
        assertEquals(2, result.getContent().get(0).getTrains().size());
    }

    // TC_08: processTrainsFromResponse with null response → returns empty trains list
    @Test
    void TC_08_processTrainsFromResponse_NullResponse() {
        doReturn(null).when(seatService)
            .getSefer(anyInt(), anyString(), anyInt(), anyString(), any());

        LocalDateTime date = LocalDateTime.now();
        TrainSeatsResponseDTO result = seatService.getDetailedAvailableSeats(1, "A", 2, "B", date);

        assertNotNull(result);
        assertNotNull(result.getTrains());
        assertTrue(result.getTrains().isEmpty());
    }

    // TC_09: getAvailableTickets throws RuntimeException when API call fails
    @Test
    void TC_09_getAvailableTickets_InvalidApiResponse_ThrowsRuntimeException() {
        doThrow(new RuntimeException("API Error")).when(seatService)
            .getSefer(anyInt(), anyString(), anyInt(), anyString(), any());

        assertThrows(RuntimeException.class, () ->
            seatService.getAvailableTickets(1, "A", 2, "B", LocalDateTime.now())
        );
    }

    // TC_10: collectTrainsForDateRange with startDate == endDate → getSefer called exactly once
    @Test
    void TC_10_collectTrainsForDateRange_SameDayCallsGetSeferOnce() {
        SeferResponseDto response = buildResponse("Y1", 2);
        doReturn(response).when(seatService)
            .getSefer(anyInt(), anyString(), anyInt(), anyString(), any());

        LocalDateTime today = LocalDateTime.now().withHour(10).withMinute(0).withSecond(0);
        seatService.getAvailableSeatsBetweenDates(1, "A", 2, "B", today, today, "EKONOMI");

        verify(seatService, times(1))
            .getSefer(eq(1), eq("A"), eq(2), eq("B"), any(LocalDateTime.class));
    }
}
