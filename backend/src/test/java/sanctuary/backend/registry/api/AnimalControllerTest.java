package sanctuary.backend.registry.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import sanctuary.backend.registry.application.RegisterAnimal;
import sanctuary.backend.registry.application.TransferAnimal;
import sanctuary.backend.registry.domain.Animal;
import sanctuary.backend.registry.domain.AnimalAssignment;
import sanctuary.backend.registry.infrastructure.AnimalAssignmentRepository;
import sanctuary.backend.registry.infrastructure.AnimalRepository;

/** les réponses HTTP de l'API des animaux sans démarrer Spring */
class AnimalControllerTest {

    private final AnimalRepository animals = mock(AnimalRepository.class);
    private final AnimalAssignmentRepository assignments = mock(AnimalAssignmentRepository.class);
    private final RegisterAnimal registerAnimal = mock(RegisterAnimal.class);
    private final TransferAnimal transferAnimal = mock(TransferAnimal.class);
    private final MockMvc api = MockMvcBuilders
            .standaloneSetup(new AnimalController(animals, assignments, registerAnimal, transferAnimal))
            .setControllerAdvice(new RegistryErrors())
            .build();

    @Test
    void answers404ForAnUnknownAnimal() throws Exception {
        when(animals.findById("fantome")).thenReturn(Optional.empty());

        api.perform(get("/api/registre/animaux/fantome"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erreur").value("animal inconnu fantome"));
    }

    @Test
    void answers409WhenTheEnclosureIsFull() throws Exception {
        when(transferAnimal.handle(eq("nayla"), eq("infirmerie"), any()))
                .thenThrow(new IllegalStateException("l'enclos infirmerie est plein avec une capacité de 1"));

        api.perform(post("/api/registre/animaux/nayla/transferts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enclosureId\":\"infirmerie\",\"date\":\"2026-10-08\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void answers400ForAnArrivalBeforeBirth() throws Exception {
        api.perform(post("/api/registre/animaux").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"x\",\"name\":\"X\",\"species\":\"Lynx\",\"sex\":\"MALE\","
                                + "\"birthDate\":\"2026-10-02\",\"arrivalDate\":\"2026-10-01\",\"enclosureId\":\"infirmerie\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registersAnAnimalWithItsCurrentEnclosure() throws Exception {
        Animal pepite = new Animal("pepite", "Pépite", "Lynx boréal", Animal.Sex.FEMALE, null,
                LocalDate.parse("2026-10-01"));
        when(registerAnimal.handle(any(), eq("infirmerie"))).thenReturn(pepite);
        when(assignments.findByAnimalIdOrderByStartDateDesc("pepite")).thenReturn(List.of(
                new AnimalAssignment("pepite", "infirmerie", LocalDate.parse("2026-10-01"))));

        api.perform(post("/api/registre/animaux").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"pepite\",\"name\":\"Pépite\",\"species\":\"Lynx boréal\",\"sex\":\"FEMALE\","
                                + "\"arrivalDate\":\"2026-10-01\",\"enclosureId\":\"infirmerie\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.enclosureId").value("infirmerie"));
    }
}
