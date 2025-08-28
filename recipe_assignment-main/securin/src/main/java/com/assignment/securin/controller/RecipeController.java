package com.assignment.securin.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.web.bind.annotation.*;

import com.assignment.securin.entity.Recipe;
import com.assignment.securin.service.RecipeService;
import com.assignment.securin.service.RecipeSpecifications;

import java.util.*;

@RestController
@RequestMapping("/api/recipes")
@CrossOrigin(origins = "http://localhost:3000")
public class RecipeController {

    @Autowired
    private RecipeService recipeService;

    @GetMapping
    public Map<String, Object> getAllRecipes(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit
    ) {
        Page<Recipe> recipes = recipeService.getAllRecipes(page, limit);

        Map<String, Object> response = new HashMap<>();
        response.put("page", page);
        response.put("limit", limit);
        response.put("total", recipes.getTotalElements());
        response.put("data", recipes.getContent());
        return response;
    }

    @GetMapping("/search")
    public List<Recipe> searchRecipes(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String cuisine,
            @RequestParam(required = false) String rating,
            @RequestParam(required = false) String total_time
    ) {
        Specification<Recipe> spec = Specification.where(null);

        if (title != null && !title.trim().isEmpty()) {
            spec = spec.and(RecipeSpecifications.hasTitle(title));
        }

        if (cuisine != null && !cuisine.trim().isEmpty()) {
            spec = spec.and(RecipeSpecifications.hasCuisine(cuisine));
        }

        if (rating != null && !rating.trim().isEmpty()) {
            String op = rating.replaceAll("[0-9.]", "");  
            Float val = Float.valueOf(rating.replaceAll("[^0-9.]", "")); 
            spec = spec.and(RecipeSpecifications.hasRating(op, val));
        }

        if (total_time != null && !total_time.trim().isEmpty()) {
            String op = total_time.replaceAll("[0-9]", ""); 
            Integer val = Integer.valueOf(total_time.replaceAll("[^0-9]", ""));
            spec = spec.and(RecipeSpecifications.hasTotalTime(op, val));
        }

        return recipeService.searchRecipes(spec);
    }

}
