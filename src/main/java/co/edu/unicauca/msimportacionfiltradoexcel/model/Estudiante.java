package co.edu.unicauca.msimportacionfiltradoexcel.model;

// Estudiante.java

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Estudiante {
    private String codigo;
    private String usuario;
    private String nombres;
    private String apellidos;
    private String programa;
    private LocalDateTime fechaRegistro;
    private List<SolicitudElectiva> solicitudes;
}


