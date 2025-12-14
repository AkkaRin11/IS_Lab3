package ru.akkarin.is_lab2.dto;

import lombok.Data;

import java.io.Serializable;

@Data
public class LocationDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long id;
    private Double x; // Поле не может быть null
    private Double y; // Поле не может быть null
    private String name; // Поле не может быть null
}
