package com.sakkoldal.backend.model.dto;

import java.time.LocalDate;

public record GameFilter(String opponent, String result, String control, LocalDate from, LocalDate to,
        Integer page, Integer size) {}
