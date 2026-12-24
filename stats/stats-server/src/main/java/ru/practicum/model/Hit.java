package ru.practicum.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "endpoint_hits")
public class Hit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;
    @Column(name = "app",nullable = false)
    private String app;
    @Column(name = "uri",nullable = false)
    private String uri;
    @Column(name = "ip",nullable = false)
    private String ip;
    @Column(name = "timestamp",nullable = false)
    private LocalDateTime timestamp;
}
