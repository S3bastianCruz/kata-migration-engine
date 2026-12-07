package org.acme.model;
import jakarta.ws.rs.HeaderParam;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder

public class BaseHeaders {

    @HeaderParam("X-RqUID")
    @NotBlank(message = "El header X-RqUID es obligatorio")
    @Pattern(regexp = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$", message = "El header X-RqUID debe ser un UUID válido")
    private String rqUid;

    @HeaderParam("X-User")
    @Pattern(regexp = "jcruz40", message = "El header X-User no se encuentra autorizado")
    @Size(min = 5, max = 50, message = "El header X-User debe tener entre 5 y 50 caracteres")
    private String user;

    @HeaderParam("X-IPAddr")
    @NotBlank(message = "El header X-IPAddr es obligatorio")
    @Pattern(regexp = "^(?:[0-9]{1,3}\\.){3}[0-9]{1,3}$", message = "El header X-IPAddr debe ser una dirección IP válida")
    private String ipAddress;

}
