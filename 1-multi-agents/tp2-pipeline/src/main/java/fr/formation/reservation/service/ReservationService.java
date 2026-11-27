package fr.formation.reservation.service;

import fr.formation.reservation.exception.ChevauchementException;
import fr.formation.reservation.exception.ReservationInconnueException;
import fr.formation.reservation.exception.ReservationInvalideException;
import fr.formation.reservation.exception.SalleInconnueException;
import fr.formation.reservation.model.Reservation;
import fr.formation.reservation.model.ReservationRequest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ReservationService {

    private static final Duration DUREE_MIN = Duration.ofMinutes(15);
    private static final Duration DUREE_MAX = Duration.ofHours(8);

    private final SalleService salleService;
    private final List<Reservation> reservations = new ArrayList<>();
    private long prochainId = 1;

    public ReservationService(SalleService salleService) {
        this.salleService = salleService;
    }

    public synchronized Reservation creer(ReservationRequest req) {
        LocalDateTime debut = req.debutParse();
        LocalDateTime fin = req.finParse();
        if (salleService.trouver(req.salle()).isEmpty()) {
            throw new SalleInconnueException(req.salle());
        }
        if (!fin.isAfter(debut)) {
            throw new ReservationInvalideException("La fin doit être postérieure au début");
        }
        Duration duree = Duration.between(debut, fin);
        if (duree.compareTo(DUREE_MIN) < 0) {
            throw new ReservationInvalideException("La durée minimale est de 15 minutes");
        }
        if (duree.compareTo(DUREE_MAX) > 0) {
            throw new ReservationInvalideException("La durée maximale est de 8 heures");
        }
        boolean chevauche = reservations.stream().anyMatch(r ->
                r.salle().equals(req.salle()) && debut.isBefore(r.fin()) && fin.isAfter(r.debut()));
        if (chevauche) {
            throw new ChevauchementException("Le créneau chevauche une réservation existante");
        }
        Reservation r = new Reservation(prochainId++, req.salle(), debut, fin, req.organisateur());
        reservations.add(r);
        return r;
    }

    public synchronized List<Reservation> lister(String salle) {
        if (salleService.trouver(salle).isEmpty()) {
            throw new SalleInconnueException(salle);
        }
        return reservations.stream()
                .filter(r -> r.salle().equals(salle))
                .sorted(Comparator.comparing(Reservation::debut))
                .toList();
    }

    public synchronized void supprimer(long id) {
        if (!reservations.removeIf(r -> r.id() == id)) {
            throw new ReservationInconnueException(id);
        }
    }
}
