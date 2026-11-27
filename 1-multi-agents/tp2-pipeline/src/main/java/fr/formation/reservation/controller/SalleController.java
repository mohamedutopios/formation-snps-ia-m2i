package fr.formation.reservation.controller;

import fr.formation.reservation.model.Salle;
import fr.formation.reservation.service.SalleService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SalleController {

    private final SalleService service;

    public SalleController(SalleService service) {
        this.service = service;
    }

    @GetMapping("/salles")
    public List<Salle> salles() {
        return service.lister();
    }
}
