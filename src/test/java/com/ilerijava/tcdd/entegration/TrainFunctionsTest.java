package com.ilerijava.tcdd.entegration;

import com.ilerijava.tcdd.entegration.DTO.AvailableSeatsDTO;
import com.ilerijava.tcdd.entegration.DTO.SeferResponseDto;
import com.ilerijava.tcdd.entegration.util.TrainFunctions;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TrainFunctionsTest {

    private SeferResponseDto.Train buildTrain(String code, int count) {
        SeferResponseDto.CabinClassDetail detail = new SeferResponseDto.CabinClassDetail(1, "Test", code);
        SeferResponseDto.CabinClass cabin = new SeferResponseDto.CabinClass(detail, count);
        SeferResponseDto.AvailableFareInfo fareInfo = new SeferResponseDto.AvailableFareInfo(List.of(cabin));
        return new SeferResponseDto.Train(
            1, "001", "Test Train", "Test Express", "IC", "L1",
            false, 100, 1, 2,
            List.of(fareInfo), List.of()
        );
    }

    @Test
    void TC_01_updateSeatCount_Ekonomi() {
        SeferResponseDto.Train train = buildTrain("Y1", 2);
        AvailableSeatsDTO result = TrainFunctions.createSeatInfo(train, "ALL");
        assertEquals(2, result.getEkonomiSeats());
        assertEquals(0, result.getYatakliSeats());
        assertEquals(0, result.getWheelchairSeats());
    }

    @Test
    void TC_02_updateSeatCount_Yatakli() {
        SeferResponseDto.Train train = buildTrain("B", 1);
        AvailableSeatsDTO result = TrainFunctions.createSeatInfo(train, "ALL");
        assertEquals(0, result.getEkonomiSeats());
        assertEquals(1, result.getYatakliSeats());
        assertEquals(0, result.getWheelchairSeats());
    }

    @Test
    void TC_03_updateSeatCount_Wheelchair() {
        SeferResponseDto.Train train = buildTrain("DSB", 3);
        AvailableSeatsDTO result = TrainFunctions.createSeatInfo(train, "ALL");
        assertEquals(0, result.getEkonomiSeats());
        assertEquals(0, result.getYatakliSeats());
        assertEquals(3, result.getWheelchairSeats());
    }

    @Test
    void TC_04_updateSeatCount_Unknown() {
        SeferResponseDto.Train train = buildTrain("UNK", 5);
        AvailableSeatsDTO result = TrainFunctions.createSeatInfo(train, "ALL");
        assertEquals(0, result.getEkonomiSeats());
        assertEquals(0, result.getYatakliSeats());
        assertEquals(0, result.getWheelchairSeats());
        assertEquals(0, result.getTotalSeats());
    }
}
