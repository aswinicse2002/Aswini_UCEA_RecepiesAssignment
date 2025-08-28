package com.assignment.securin.entity;


import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "recipes")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Recipe {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String cuisine;
    private String title;
    private Float rating;
    private Integer prep_time;
    private Integer cook_time;
    private Integer total_time;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String serves;

    @ElementCollection
    @CollectionTable(
        name = "recipe_nutrients",
        joinColumns = @JoinColumn(name = "recipe_id")
    )
    @Column(name = "nutrient")
    private List<String> nutrients;
}
