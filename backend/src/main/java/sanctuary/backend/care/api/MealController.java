package sanctuary.backend.care.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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

@RestController
@RequestMapping("/api/soins/repas")
public class MealController {

    private final RecordMeal recordMeal;
    private final ListMeals listMeals;

    public MealController(RecordMeal recordMeal, ListMeals listMeals) {
        this.recordMeal = recordMeal;
        this.listMeals = listMeals;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MealView record(@RequestBody NewMeal request) {
        String keeperId = request.author() != null && !request.author().isBlank()
                ? request.author().trim()
                : (request.keeperId() != null && !request.keeperId().isBlank() ? request.keeperId().trim() : "camille");
        Eaten eaten = Eaten.fromString(request.eaten());
        Meal saved = recordMeal.handle(
                request.animalId(),
                keeperId,
                request.food(),
                request.quantityGrams(),
                eaten,
                request.mealAt() != null ? request.mealAt() : Instant.now()
        );
        return MealView.of(saved);
    }

    @GetMapping
    public List<MealView> list(@RequestParam(name = "enclos", required = false) String enclosureId,
                               @RequestParam(name = "animalId", required = false) String animalId) {
        return listMeals.list(enclosureId, animalId).stream()
                .map(MealView::of)
                .toList();
    }

    @GetMapping("/{id}")
    public MealView get(@PathVariable UUID id) {
        return MealView.of(listMeals.get(id));
    }

    public record NewMeal(
            String animalId,
            String author,
            String keeperId,
            String food,
            int quantityGrams,
            String eaten,
            Instant mealAt
    ) {
    }

    public record MealView(
            UUID id,
            String animalId,
            String author,
            String keeperId,
            String food,
            int quantityGrams,
            String eaten,
            Instant mealAt
    ) {
        public static MealView of(Meal m) {
            return new MealView(
                    m.id(),
                    m.animalId(),
                    m.keeperId(),
                    m.keeperId(),
                    m.food(),
                    m.quantityGrams(),
                    m.eaten().name(),
                    m.mealAt()
            );
        }
    }
}
