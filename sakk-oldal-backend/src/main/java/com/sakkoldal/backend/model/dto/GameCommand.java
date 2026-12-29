package com.sakkoldal.backend.model.dto;

public record GameCommand(String action, String control, String code, String id, Integer ply,
                   String from, String to, String promotion) {}
