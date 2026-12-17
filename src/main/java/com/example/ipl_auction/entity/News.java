package com.example.ipl_auction.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Entity
@Table(name = "news")
@Data
public class News {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    @Column(length = 1000)
    private String summary;
    private String category;
    private String sourceUrl;
    private LocalDate publishDate = LocalDate.now();
}
