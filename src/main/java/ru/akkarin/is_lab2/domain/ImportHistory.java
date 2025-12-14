package ru.akkarin.is_lab2.domain;

import jakarta.persistence.*;
import lombok.Data;
import ru.akkarin.is_lab2.enm.ImportStatus;

import java.time.LocalDateTime;

@Entity
@Table(name = "import_history")
@Data
public class ImportHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false) // MinIO object name
    private String objectName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ImportStatus status;

    private Integer countAdded;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @PrePersist
    protected void onCreate() {
        this.timestamp = LocalDateTime.now();
    }
}
