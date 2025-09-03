package co.edu.unicauca.msimportacionfiltradoexcel.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import co.edu.unicauca.msimportacionfiltradoexcel.model.Estudiante;
import co.edu.unicauca.msimportacionfiltradoexcel.util.ExcelReader;

import java.util.List;

@Service
public class ImportarService {
    private final ExcelReader excelReader;

    public ImportarService(ExcelReader excelReader) {
        this.excelReader = excelReader;
    }

    public List<Estudiante> procesarExcel(MultipartFile file) throws Exception {
        return excelReader.leerExcel(file.getInputStream());
    }
}

