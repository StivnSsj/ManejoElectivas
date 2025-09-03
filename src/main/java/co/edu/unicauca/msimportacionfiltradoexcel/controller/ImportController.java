package co.edu.unicauca.msimportacionfiltradoexcel.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import co.edu.unicauca.msimportacionfiltradoexcel.model.Estudiante;
import co.edu.unicauca.msimportacionfiltradoexcel.service.ImportarService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/importar")
public class ImportController {

    private final ImportarService importarService;

    public ImportController(ImportarService importarService) {
        this.importarService = importarService;
    }

    @PostMapping("/excel")
    public ResponseEntity<?> importarExcel(@RequestParam("file") MultipartFile file) {
        try {
            List<Estudiante> estudiantes = importarService.procesarExcel(file);
            return ResponseEntity.ok(estudiantes);
        } catch (Exception e) {
            // Respuesta con detalle para depurar rápidamente
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "error", e.getClass().getSimpleName(),
                            "message", e.getMessage() == null ? "Error al procesar Excel" : e.getMessage()
                    ));
        }
    }
}
