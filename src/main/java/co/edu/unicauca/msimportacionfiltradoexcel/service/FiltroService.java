package co.edu.unicauca.msimportacionfiltradoexcel.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import co.edu.unicauca.msimportacionfiltradoexcel.model.Estudiante;

@Service
public class FiltroService {

    public List<Estudiante> filtrarDuplicados(List<Estudiante> lista) {
        Map<String, Estudiante> mapa = new LinkedHashMap<>();
        for (Estudiante e : lista) {
            // Solo guarda la primera aparición del código
            mapa.putIfAbsent(e.getCodigo(), e);
        }
        return new ArrayList<>(mapa.values());
    }
}
