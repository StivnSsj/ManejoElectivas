package co.edu.unicauca.msimportacionfiltradoexcel.model;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SolicitudElectiva {
    private String nombreElectiva;
    private int prioridad; // 1 a 8
}

