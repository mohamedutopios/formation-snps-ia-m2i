package fr.formation.reservation.exception;

import fr.formation.reservation.model.ErreurReponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GestionErreurs {

    private static ResponseEntity<ErreurReponse> reponse(int status, String message) {
        return ResponseEntity.status(status).body(new ErreurReponse(message));
    }

    @ExceptionHandler({SalleInconnueException.class, ReservationInconnueException.class})
    public ResponseEntity<ErreurReponse> introuvable(RuntimeException e) {
        return reponse(404, e.getMessage());
    }

    @ExceptionHandler(ReservationInvalideException.class)
    public ResponseEntity<ErreurReponse> invalide(ReservationInvalideException e) {
        return reponse(422, e.getMessage());
    }

    @ExceptionHandler(ChevauchementException.class)
    public ResponseEntity<ErreurReponse> conflit(ChevauchementException e) {
        return reponse(409, e.getMessage());
    }

    @ExceptionHandler(RequeteInvalideException.class)
    public ResponseEntity<ErreurReponse> requeteInvalide(RequeteInvalideException e) {
        return reponse(400, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErreurReponse> champsInvalides(MethodArgumentNotValidException e) {
        return reponse(400, "Requête invalide : champ manquant ou vide");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErreurReponse> corpsIllisible(HttpMessageNotReadableException e) {
        return reponse(400, "Corps de requête absent, malformé ou date non ISO 8601");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErreurReponse> parametreAbsent(MissingServletRequestParameterException e) {
        return reponse(400, "Paramètre manquant : " + e.getParameterName());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErreurReponse> typeInvalide(MethodArgumentTypeMismatchException e) {
        return reponse(400, "Paramètre invalide : " + e.getName());
    }
}
