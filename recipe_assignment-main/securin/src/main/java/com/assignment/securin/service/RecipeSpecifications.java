package com.assignment.securin.service;

import org.springframework.data.jpa.domain.Specification;

import com.assignment.securin.entity.Recipe;

public class RecipeSpecifications {

    public static Specification<Recipe> hasTitle(String title) {
        return (root, query, builder) ->
            builder.like(
                builder.lower(root.get("title")),
                "%" + title.toLowerCase() + "%"
            );
    }

    public static Specification<Recipe> hasCuisine(String cuisine) {
        return (root, query, builder) ->
            builder.like(
                builder.lower(root.get("cuisine")),
                "%" + cuisine.toLowerCase() + "%"
            );
    }

    public static Specification<Recipe> hasRating(String operator, Float value) {
        return (root, query, builder) -> {
            switch (operator) {
                case ">":  return builder.greaterThan(root.get("rating"), value);
                case "<":  return builder.lessThan(root.get("rating"), value);
                case ">=": return builder.greaterThanOrEqualTo(root.get("rating"), value);
                case "<=": return builder.lessThanOrEqualTo(root.get("rating"), value);
                default:   return builder.equal(root.get("rating"), value);
            }
        };
    }

    public static Specification<Recipe> hasTotalTime(String operator, Integer value) {
        return (root, query, builder) -> {
            switch (operator) {
                case ">":  return builder.greaterThan(root.get("totalTime"), value);
                case "<":  return builder.lessThan(root.get("totalTime"), value);
                case ">=": return builder.greaterThanOrEqualTo(root.get("totalTime"), value);
                case "<=": return builder.lessThanOrEqualTo(root.get("totalTime"), value);
                default:   return builder.equal(root.get("totalTime"), value);
            }
        };
    }
}
