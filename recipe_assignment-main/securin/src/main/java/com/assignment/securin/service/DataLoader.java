package com.assignment.securin.service;


import com.assignment.securin.entity.Recipe;
import com.assignment.securin.repository.RecipeRepository;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class DataLoader implements CommandLineRunner {

    private final RecipeRepository recipeRepository;

    public DataLoader(RecipeRepository recipeRepository) {
        this.recipeRepository = recipeRepository;
    }

    @Override
    public void run(String... args) throws Exception {
    	ObjectMapper mapper = new ObjectMapper();
    	mapper.enable(JsonParser.Feature.ALLOW_NON_NUMERIC_NUMBERS);
    	JsonNode root = mapper.readTree(new ClassPathResource("US_recipes.json").getFile());


        for (JsonNode node : root) {
            Recipe recipe = new Recipe();

            recipe.setCuisine(node.path("cuisine").asText(null));
            recipe.setTitle(node.path("title").asText(null));

            recipe.setRating(parseFloat(node.path("rating").asText()));
            recipe.setPrep_time(parseInt(node.path("prep_time").asText()));
            recipe.setCook_time(parseInt(node.path("cook_time").asText()));
            recipe.setTotal_time(parseInt(node.path("total_time").asText()));

            recipe.setDescription(node.path("description").asText(null));
            recipe.setServes(node.path("serves").asText(null));

            List<String> nutrientsList = new ArrayList<>();
            if (node.has("nutrients") && node.get("nutrients").isObject()) {
                node.get("nutrients").fields().forEachRemaining(entry -> {
                    String value = entry.getValue().asText(null);
                    if (value != null && !value.equalsIgnoreCase("NaN")) {
                        nutrientsList.add(entry.getKey() + ": " + value);
                    }
                });
            }
            recipe.setNutrients(nutrientsList);

            recipeRepository.save(recipe);
        }

        System.out.println("Recipes imported successfully: " + recipeRepository.count());
    }

    private Float parseFloat(String val) {
        try {
            return (val == null || val.equalsIgnoreCase("NaN")) ? null : Float.parseFloat(val);
        } catch (Exception e) {
            return null;
        }
    }

    private Integer parseInt(String val) {
        try {
            return (val == null || val.equalsIgnoreCase("NaN")) ? null : Integer.parseInt(val);
        } catch (Exception e) {
            return null;
        }
    }
}
