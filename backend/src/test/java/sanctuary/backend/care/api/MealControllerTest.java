package sanctuary.backend.care.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import sanctuary.backend.care.application.ListMeals;
import sanctuary.backend.care.application.RecordMeal;
import sanctuary.backend.care.domain.Eaten;
import sanctuary.backend.care.domain.Meal;

class MealControllerTest {

    private final RecordMeal recordMeal = mock(RecordMeal.class);
    private final ListMeals listMeals = mock(ListMeals.class);
    private final MockMvc api = MockMvcBuilders
            .standaloneSetup(new MealController(recordMeal, listMeals))
            .setControllerAdvice(new CareErrors())
            .build();

    @Test
    void recordsAMealAndReturnsCreated() throws Exception {
        UUID id = UUID.randomUUID();
        Instant now = Instant.parse("2026-10-14T12:00:00Z");
        Meal meal = new Meal(id, "nayla", "camille", "Poisson", 300, Eaten.ALL, now);

        when(recordMeal.handle(eq("nayla"), eq("camille"), eq("Poisson"), eq(300), eq(Eaten.ALL), any()))
                .thenReturn(meal);

        api.perform(post("/api/soins/repas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "animalId": "nayla",
                                  "author": "camille",
                                  "food": "Poisson",
                                  "quantityGrams": 300,
                                  "eaten": "ALL"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.animalId").value("nayla"))
                .andExpect(jsonPath("$.author").value("camille"))
                .andExpect(jsonPath("$.food").value("Poisson"))
                .andExpect(jsonPath("$.quantityGrams").value(300))
                .andExpect(jsonPath("$.eaten").value("ALL"));
    }

    @Test
    void listsMealsByEnclosure() throws Exception {
        UUID id = UUID.randomUUID();
        Meal meal = new Meal(id, "nayla", "camille", "Poisson", 300, Eaten.ALL, Instant.now());
        when(listMeals.list(eq("bassin-loutres"), any())).thenReturn(List.of(meal));

        api.perform(get("/api/soins/repas?enclos=bassin-loutres"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].animalId").value("nayla"))
                .andExpect(jsonPath("$[0].food").value("Poisson"));
    }
}
