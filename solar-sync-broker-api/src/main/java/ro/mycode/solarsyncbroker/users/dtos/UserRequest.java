package ro.mycode.solarsyncbroker.users.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ro.mycode.solarsyncbroker.users.model.UserType;

public record UserRequest(
        @NotBlank(message = "Email-ul este obligatoriu")
        @Email(message = "Formatul email-ului este invalid")
        @Size(max = 100, message = "Email-ul poate avea cel mult 100 de caractere")
        String email,

        @NotBlank(message = "Parola este obligatorie")
        @Size(min = 8, max = 50, message = "Parola trebuie sa aiba intre 8 si 50 de caractere")
        String password,

        @NotBlank(message = "Numele este obligatoriu")
        @Size(max = 100, message = "Numele poate avea cel mult 100 de caractere")
        String firstName,

        @NotBlank(message = "Prenumele este obligatoriu")
        @Size(max = 100, message = "Prenumele poate avea cel mult 100 de caractere")
        String lastName,

        @Min(value = 18, message = "Trebuie sa ai cel putin 18 ani")
        int age,

        @NotNull(message = "Tipul utilizatorului este obligatoriu")
        UserType userType
) {
}
