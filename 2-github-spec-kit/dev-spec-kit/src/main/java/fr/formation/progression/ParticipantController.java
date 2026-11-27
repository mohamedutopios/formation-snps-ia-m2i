package fr.formation.progression;

import org.springframework.http.HttpStatus;
import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
public class ParticipantController {

    private final ParticipantService service;

    public ParticipantController(ParticipantService service) {
        this.service = service;
    }

    @PostMapping("/participants")
    @ResponseStatus(HttpStatus.CREATED)
    public Participant inscrire(@Valid @RequestBody ParticipantRequest request) {
        return service.inscrire(request.nom(), request.email());
    }

    @GetMapping("/participants")
    public List<Participant> lister() {
        return service.lister();
    }

    @DeleteMapping("/participants/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retirer(@PathVariable long id) {
        service.retirer(id);
    }
}
