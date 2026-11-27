package fr.formation.reservation.exception;

public class ReservationInconnueException extends RuntimeException {
    public ReservationInconnueException(long id) {
        super("Réservation inconnue : " + id);
    }
}
