package sanctuary.backend.care.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import sanctuary.backend.care.application.ListMeals;
import sanctuary.backend.care.application.RecordMeal;
import sanctuary.backend.care.domain.Eaten;
import sanctuary.backend.care.domain.Meal;

/**
 * les repas donnés aux animaux du plus récent au plus ancien
 * pas d'authentification pour l'instant on l'ajoutera avec le module dédié
 */
@RestController
@RequestMapping("/api/soins/repas")
class MealController {

    private final RecordMeal recordMeal;
    private final ListMeals listMeals;

    MealController(RecordMeal recordMeal, ListMeals listMeals) {
        this.recordMeal = recordMeal;
        this.listMeals = listMeals;
    }

    // un animal ou un enclos et une période facultative du et au inclus
    @GetMapping
    List<MealView> list(@RequestParam(name = "animal", required = false) String animalId,
                        @RequestParam(name = "enclos", required = false) String enclosureId,
                        @RequestParam(name = "du", required = false) Instant from,
                        @RequestParam(name = "au", required = false) Instant to) {
        return listMeals.list(animalId, enclosureId, from, to).stream().map(MealView::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    MealView serve(@RequestBody NewMeal request) {
        return MealView.of(recordMeal.handle(request.animalId(), request.author(), request.mealAt(),
                request.food(), request.quantityGrams(), request.eaten()));
    }

    record NewMeal(String animalId, String author, Instant mealAt, String food, double quantityGrams,
                   Eaten eaten) {
    }

    record MealView(UUID id, String animalId, String author, Instant mealAt, String food,
                    double quantityGrams, String eaten) {

        static MealView of(Meal meal) {
            return new MealView(meal.id(), meal.animalId(), meal.author(), meal.mealAt(), meal.food(),
                    meal.quantityGrams(), meal.eaten().name());
        }
    }
}
