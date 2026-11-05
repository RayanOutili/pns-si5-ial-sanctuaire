package sanctuary.backend.care.api;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.SerializationFeature;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import sanctuary.backend.care.application.CareAnimals;
import sanctuary.backend.care.application.ListMeals;
import sanctuary.backend.care.application.RecordMeal;
import sanctuary.backend.care.domain.Eaten;
import sanctuary.backend.care.domain.Meal;
import sanctuary.backend.care.domain.MealRepository;
import sanctuary.backend.care.domain.Period;
import sanctuary.backend.registry.application.RegistryDirectory;

/** les réponses HTTP des repas avec de vrais cas d'usage et des dépôts simulés */
class MealControllerTest {

    private final MealRepository meals = mock(MealRepository.class);
    private final RegistryDirectory registry = mock(RegistryDirectory.class);
    private final CareAnimals animals = new CareAnimals(registry);
    private final MockMvc api = MockMvcBuilders
            .standaloneSetup(new MealController(new RecordMeal(meals, animals), new ListMeals(meals, animals)))
            // les dates en texte ISO comme le fait la configuration Jackson de Spring Boot
            .setMessageConverters(new MappingJackson2HttpMessageConverter(Jackson2ObjectMapperBuilder.json()
                    .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build()))
            .setControllerAdvice(new CareErrors())
            .build();

    private ResultActions postMeal(String body) throws Exception {
        return api.perform(post("/api/soins/repas").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void createsAMealAndAnswers201() throws Exception {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);

        postMeal("{\"animalId\":\"nayla\",\"author\":\"camille\",\"food\":\"poisson\","
                + "\"quantityGrams\":450,\"eaten\":\"PARTLY\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.food").value("poisson"))
                .andExpect(jsonPath("$.eaten").value("PARTLY"))
                .andExpect(jsonPath("$.quantityGrams").value(450.0));
    }

    @Test
    void answers404ForAnUnknownAnimal() throws Exception {
        postMeal("{\"animalId\":\"fantome\",\"author\":\"camille\",\"food\":\"poisson\","
                + "\"quantityGrams\":450,\"eaten\":\"ALL\"}")
                .andExpect(status().isNotFound());
    }

    @Test
    void answers400ForAnUnknownEatenValue() throws Exception {
        postMeal("{\"animalId\":\"nayla\",\"author\":\"camille\",\"food\":\"poisson\","
                + "\"quantityGrams\":450,\"eaten\":\"BEAUCOUP\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreur").value(org.hamcrest.Matchers.containsString("illisible")));
    }

    @Test
    void answers400WithoutAQuantity() throws Exception {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);

        postMeal("{\"animalId\":\"nayla\",\"author\":\"camille\",\"food\":\"poisson\",\"eaten\":\"ALL\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreur").value(org.hamcrest.Matchers.containsString("grammes")));
    }

    @Test
    void listsTheMealsOfAnEnclosure() throws Exception {
        when(registry.subjectExists("enclosure", "bassin-loutres")).thenReturn(true);
        when(registry.animalsIn("bassin-loutres")).thenReturn(List.of("nayla"));
        Meal meal = Meal.serve("nayla", "camille", Instant.parse("2026-10-18T08:00:00Z"), "poisson", 450,
                Eaten.NOTHING, Instant.parse("2026-10-18T09:00:00Z"));
        when(meals.findByAnimals(Set.of("nayla"), Period.ALL)).thenReturn(List.of(meal));

        api.perform(get("/api/soins/repas").param("enclos", "bassin-loutres"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eaten").value("NOTHING"));
        verify(meals).findByAnimals(Set.of("nayla"), Period.ALL);
    }

    @Test
    void answers400ForAnInvertedPeriod() throws Exception {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);

        api.perform(get("/api/soins/repas").param("animal", "nayla")
                        .param("du", "2026-10-19T00:00:00Z").param("au", "2026-10-18T00:00:00Z"))
                .andExpect(status().isBadRequest());
    }
}
