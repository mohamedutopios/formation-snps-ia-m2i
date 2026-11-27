package fr.formation.reservation.model;

import java.time.LocalDateTime;

public record Reservation(long id, String salle, LocalDateTime debut, LocalDateTime fin, String organisateur) {}
