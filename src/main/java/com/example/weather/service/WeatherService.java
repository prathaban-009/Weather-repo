package com.example.weather.service;

import java.time.LocalDate;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import com.example.weather.dto.MonthlyStatsDTO;
import com.example.weather.dto.WeatherDetailDTO;
import com.example.weather.dto.WeatherSummaryDTO;
import com.example.weather.entity.WeatherEntity;
import com.example.weather.repository.WeatherRepository;
import com.example.weather.spec.WeatherSpecification;

@Service
public class WeatherService {

    private final WeatherRepository repository;

    public WeatherService(WeatherRepository repository) {
        this.repository = repository;
    }

    public List<WeatherDetailDTO> filterWeather(
            String condition,
            LocalDate date,
            Integer month,
            Integer year) {

        Specification<WeatherEntity> spec = Specification.where(WeatherSpecification.hasCondition(condition))
                .and(WeatherSpecification.hasDate(date))
                .and(WeatherSpecification.hasMonth(month))
                .and(WeatherSpecification.hasYear(year));

        return repository.findAll(spec).stream()
                .map(e -> new WeatherDetailDTO(
                        e.getRecordDate(),
                        e.getWeatherCondition(),
                        e.getTemperature(),
                        e.getHumidity(),
                        e.getPressure()))
                .collect(Collectors.toList());
    }

    public List<MonthlyStatsDTO> getMonthlyStats(int year) {
        List<WeatherEntity> yearData = repository.findAll(WeatherSpecification.hasYear(year));

        // Group by month
        Map<Integer, List<WeatherEntity>> dataByMonth = yearData.stream()
                .filter(e -> e.getMonth() != null)
                .collect(Collectors.groupingBy(WeatherEntity::getMonth, TreeMap::new, Collectors.toList()));

        return dataByMonth.entrySet().stream().map(entry -> {
            Integer month = entry.getKey();
            List<WeatherEntity> monthEntities = entry.getValue();

            List<Double> temps = monthEntities.stream()
                    .map(WeatherEntity::getTemperature)
                    .filter(t -> t != null)
                    .sorted()
                    .collect(Collectors.toList());

            if (temps.isEmpty()) {
                return new MonthlyStatsDTO(month, null, null, null);
            }

            Double min = temps.get(0);
            Double max = temps.get(temps.size() - 1);
            Double median;
            int size = temps.size();
            if (size % 2 == 0) {
                median = (temps.get(size / 2 - 1) + temps.get(size / 2)) / 2;
            } else {
                median = temps.get(size / 2);
            }

            return new MonthlyStatsDTO(month, max, min, median);
        }).collect(Collectors.toList());
    }

    public Map<String, WeatherSummaryDTO> getAggregatedStats(
            String groupBy,
            String condition,
            Integer year,
            Integer month) {

        Specification<WeatherEntity> spec = Specification.where(WeatherSpecification.hasCondition(condition))
                .and(WeatherSpecification.hasYear(year))
                .and(WeatherSpecification.hasMonth(month));

        List<WeatherEntity> data = repository.findAll(spec);

        // Grouping logic
        Map<String, List<WeatherEntity>> grouped;
        switch (groupBy.toLowerCase()) {
            case "year":
                grouped = data.stream().filter(e -> e.getYear() != null)
                        .collect(Collectors.groupingBy(e -> e.getYear().toString(), TreeMap::new, Collectors.toList()));
                break;
            case "month":
                grouped = data.stream().filter(e -> e.getMonth() != null)
                        .collect(
                                Collectors.groupingBy(e -> e.getMonth().toString(), TreeMap::new, Collectors.toList()));
                break;
            case "condition":
                grouped = data.stream().filter(e -> e.getWeatherCondition() != null)
                        .collect(Collectors.groupingBy(WeatherEntity::getWeatherCondition, TreeMap::new,
                                Collectors.toList()));
                break;
            case "day":
                grouped = data.stream().filter(e -> e.getRecordDate() != null)
                        .collect(Collectors.groupingBy(e -> e.getRecordDate().toString(), TreeMap::new,
                                Collectors.toList()));
                break;
            default:
                throw new IllegalArgumentException(
                        "Invalid groupBy option: " + groupBy + ". Use year, month, day, or condition.");
        }

        // Aggregate results
        return grouped.entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> {
                    List<WeatherEntity> list = entry.getValue();
                    DoubleSummaryStatistics tempStats = list.stream()
                            .map(WeatherEntity::getTemperature)
                            .filter(t -> t != null)
                            .mapToDouble(Double::doubleValue)
                            .summaryStatistics();

                    Double avgHumidity = list.stream()
                            .map(WeatherEntity::getHumidity)
                            .filter(h -> h != null)
                            .mapToInt(Integer::intValue)
                            .average()
                            .orElse(0.0);

                    return new WeatherSummaryDTO(
                            tempStats.getMin() == Double.POSITIVE_INFINITY ? null : tempStats.getMin(),
                            tempStats.getMax() == Double.NEGATIVE_INFINITY ? null : tempStats.getMax(),
                            tempStats.getAverage(),
                            avgHumidity,
                            tempStats.getCount());
                },
                (oldV, newV) -> oldV,
                TreeMap::new));
    }
}
