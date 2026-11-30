package ru.ifmo.is.backend.entity;

import jakarta.json.bind.annotation.JsonbProperty;

public record ImportOperation(long id, String user, String status, @JsonbProperty(nillable = false) Integer added) {}
