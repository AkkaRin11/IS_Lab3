package ru.akkarin.is_lab2.dto;

import lombok.Data;

import java.io.Serializable;

@Data
public class CoordinatesDTO implements Serializable {
    private static final long serialVersionUID = 1L;
    private Long id;
    private double x; // Значение поля должно быть больше -620
    private Float y; // Максимальное значение поля: 647, Поле не может быть null
}
