package com.railway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RailwayServiceTest {

    private RailwayService service;

    @BeforeEach
    void setUp() {
        service = RailwayService.sampleData();
    }
}
