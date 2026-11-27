package fr.formation.reservation.model;

import jakarta.validation.constraints.NotBlank;
import fr.formation.reservation.exception.RequeteInvalideException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

public record ReservationRequest(
        @NotBlank String salle,
        @NotBlank String debut,
        @NotBlank String fin,
        @NotBlank String organisateur) {

    private static LocalDateTime parser(String valeur, String champ) {
        try {
            return LocalDateTime.parse(valeur);
        } catch (DateTimeParseException e) {
            throw new RequeteInvalideException("Date non ISO 8601 sans fuseau : " + champ);
        }
    }

    public LocalDateTime debutParse() {
        return parser(debut, "debut");
    }

    public LocalDateTime finParse() {
        return parser(fin, "fin");
    }
}
