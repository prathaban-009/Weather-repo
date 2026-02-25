package com.example.weather.spec;

import java.time.LocalDate;

import org.springframework.data.jpa.domain.Specification;

import com.example.weather.entity.WeatherEntity;

public class WeatherSpecification {

    public static Specification<WeatherEntity> hasCondition(String condition) { 
        return (root, query, cb) -> condition == null || condition.trim().isEmpty() ? null
                : cb.equal(
                        cb.lower(cb.trim(root.get("weatherCondition"))),
                        condition.trim().toLowerCase());
    }

    public static Specification<WeatherEntity> hasDate(LocalDate date) {
        return (root, query, cb) -> date == null ? null : cb.equal(root.get("recordDate"), date);
    }

    public static Specification<WeatherEntity> hasMonth(Integer month) {
        return (root, query, cb) -> month == null ? null : cb.equal(root.get("month"), month);
    }

    public static Specification<WeatherEntity> hasYear(Integer year) {
        return (root, query, cb) -> year == null ? null : cb.equal(root.get("year"), year);
    }
}
