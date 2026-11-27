package fr.formation.progression;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler({ MethodArgumentNotValidException.class, HttpMessageNotReadableException.class })
    public ResponseEntity<ErrorResponse> nomInvalide() {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse("Le nom est obligatoire"));
    }

    @ExceptionHandler(SessionCompleteException.class)
    public ResponseEntity<ErrorResponse> sessionComplete() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("La session est complète"));
    }

    @ExceptionHandler({ ParticipantNotFoundException.class, MethodArgumentTypeMismatchException.class })
    public ResponseEntity<ErrorResponse> participantInconnu() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("Le participant n'existe pas"));
    }
}
