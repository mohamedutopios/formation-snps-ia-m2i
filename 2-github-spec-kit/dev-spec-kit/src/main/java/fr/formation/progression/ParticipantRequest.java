package fr.formation.progression;

import jakarta.validation.constraints.NotBlank;

public record ParticipantRequest(@NotBlank String nom, String email) {
}
