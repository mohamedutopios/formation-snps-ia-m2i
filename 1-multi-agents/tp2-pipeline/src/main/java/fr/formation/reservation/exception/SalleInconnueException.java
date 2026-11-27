package fr.formation.reservation.exception;

public class SalleInconnueException extends RuntimeException {
    public SalleInconnueException(String nom) {
        super("Salle inconnue : " + nom);
    }
}
