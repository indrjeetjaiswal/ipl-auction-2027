package com.example.ipl_auction.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "players")
@Data
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String ownerId;    // Har user ke liye alag unique ID
    private String name;
    private String team;
    private String status;
    private String role;
    private boolean overseas;
    private boolean capped;
    private double price;
}
