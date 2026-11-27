package fr.formation.reservation.service;

import fr.formation.reservation.model.Salle;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class SalleService {

    private final List<Salle> salles = List.of(
            new Salle("Ada", 8), new Salle("Turing", 12), new Salle("Hopper", 4));

    public List<Salle> lister() {
        return salles;
    }

    public Optional<Salle> trouver(String nom) {
        return salles.stream().filter(s -> s.nom().equals(nom)).findFirst();
    }
}
