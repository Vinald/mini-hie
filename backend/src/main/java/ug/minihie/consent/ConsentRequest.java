package ug.minihie.consent;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ConsentRequest(@NotNull UUID clinicId) {
}
