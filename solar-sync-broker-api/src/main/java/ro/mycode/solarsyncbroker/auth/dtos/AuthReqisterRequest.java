package ro.mycode.solarsyncbroker.auth.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AuthReqisterRequest(
        @NotBlank(message = "Numele este obligatoriu")
        String firstName,

        @NotBlank(message = "Prenumele este obligatoriu")
        String lastName,

        @Email(message = "Formatul email-ului este invalid")
        @NotBlank(message = "Email-ul este obligatoriu")
        String email,

        @NotBlank(message = "Parola este obligatorie")
        @Size(min = 8, max = 50, message = "Parola trebuie sa aiba intre 8 si 50 de caractere")
        String password,

        @NotNull(message = "Varsta este obligatorie")
        @Min(value = 18, message = "Trebuie sa ai cel putin 18 ani")
        int age
) {}