package fr.formation.reservation.controller;

import fr.formation.reservation.model.Reservation;
import fr.formation.reservation.model.ReservationRequest;
import fr.formation.reservation.service.ReservationService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReservationController {

    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    @PostMapping("/reservations")
    public ResponseEntity<Reservation> creer(@Valid @RequestBody ReservationRequest requete) {
        Reservation r = service.creer(requete);
        return ResponseEntity.created(URI.create("/reservations/" + r.id())).body(r);
    }

    @GetMapping("/reservations")
    public List<Reservation> lister(@RequestParam("salle") String salle) {
        return service.lister(salle);
    }

    @DeleteMapping("/reservations/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable long id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
