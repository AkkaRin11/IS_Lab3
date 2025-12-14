package ru.akkarin.is_lab2.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.akkarin.is_lab2.domain.ImportHistory;
import ru.akkarin.is_lab2.domain.Person;

import java.util.List;

public interface ImportHistoryRepository extends JpaRepository<ImportHistory, Long> {
    List<ImportHistory> findAllByOrderByTimestampDesc();
}
