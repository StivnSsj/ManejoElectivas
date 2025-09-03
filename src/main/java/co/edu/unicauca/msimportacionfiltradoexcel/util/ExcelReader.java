package co.edu.unicauca.msimportacionfiltradoexcel.util;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import co.edu.unicauca.msimportacionfiltradoexcel.model.Estudiante;
import co.edu.unicauca.msimportacionfiltradoexcel.model.SolicitudElectiva;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;


import java.time.*;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ExcelReader {

    private static final List<DateTimeFormatter> FECHA_FORMATOS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy H:mm"),
            DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")
    );

    public List<Estudiante> leerExcel(InputStream inputStream) throws Exception {
        List<Estudiante> estudiantes = new ArrayList<>();
        DataFormatter formatter = new DataFormatter(Locale.getDefault());

        try (Workbook workbook = new XSSFWorkbook(inputStream)) {
            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> rows = sheet.iterator();

            while (rows.hasNext()) {
                Row row = rows.next();

                // Leer columnas de forma segura
                LocalDateTime fechaRegistro = leerFechaHora(row.getCell(0), formatter);
                String usuario   = getString(row.getCell(1), formatter);
                String codigo    = getString(row.getCell(2), formatter);
                String apellidos = getString(row.getCell(3), formatter);
                String nombres   = getString(row.getCell(4), formatter);
                String programa  = getString(row.getCell(5), formatter);

                // Si no hay código, ignorar fila
                if (codigo.isBlank()) continue;

                List<SolicitudElectiva> solicitudes = new ArrayList<>();
                for (int i = 6; i <= 13; i++) {
                    String electiva = getString(row.getCell(i), formatter);
                    if (!electiva.isBlank()) {
                        solicitudes.add(new SolicitudElectiva(electiva, i - 5));
                    }
                }

                Estudiante e = new Estudiante();
                e.setFechaRegistro(fechaRegistro);
                e.setUsuario(usuario);
                e.setCodigo(codigo);
                e.setApellidos(apellidos);
                e.setNombres(nombres);
                e.setPrograma(programa);
                e.setSolicitudes(solicitudes);

                estudiantes.add(e);
            }
        }
        return estudiantes;
    }

    private String getString(Cell cell, DataFormatter formatter) {
        if (cell == null) return "";
        return formatter.formatCellValue(cell).trim();
    }
    
    private LocalDateTime leerFechaHora(Cell cell, DataFormatter formatter) {
        if (cell == null) return null;
    
        // 1) Si la celda es numérica y está marcada como fecha por Excel, usarla directamente
        if (cell.getCellType() == org.apache.poi.ss.usermodel.CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getDateCellValue().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        }
    
        // 2) Leer siempre como texto (DataFormatter maneja tipos diversos)
        String texto = formatter.formatCellValue(cell).trim();
        if (texto.isBlank()) return null;
    
        // 3) Normalizar AM/PM en variantes en español/inglés (ej: "p.m.", "P.M.", "pm", "p. m.")
        texto = texto.replaceAll("(?i)a\\.\\s?m\\.", "AM")
                     .replaceAll("(?i)p\\.\\s?m\\.", "PM")
                     .replaceAll("(?i)am", "AM")
                     .replaceAll("(?i)pm", "PM")
                     .replace('\uFEFF', ' ') // quitar BOM si existe
                     .trim();
    
        // 4) Extraer la parte de zona si existe (ej: "GMT-5", "GMT-05:00", "GMT+5:30")
        //    Buscamos "GMT" seguido de signo y hora, opcional minutos
        Pattern p = Pattern.compile("(?i)\\bGMT\\s*([+-]\\d{1,2}(?::\\d{2})?)\\b");
        Matcher m = p.matcher(texto);
        String offsetNormalized = null;
        if (m.find()) {
            String offsetRaw = m.group(1); // e.g. "-5" or "-05:00" or "+5:30"
            // Normalizar a formato ±HH:MM
            if (offsetRaw.matches("[+-]\\d{1}$")) {
                String sign = offsetRaw.substring(0,1);
                String hh = "0" + offsetRaw.substring(1);
                offsetNormalized = sign + hh + ":00"; // -05 -> -05:00
            } else if (offsetRaw.matches("[+-]\\d{1,2}:\\d{2}$")) {
                // Asegurar dos dígitos en horas
                String sign = offsetRaw.substring(0,1);
                String[] parts = offsetRaw.substring(1).split(":");
                String hh = parts[0].length()==1 ? "0"+parts[0] : parts[0];
                offsetNormalized = sign + hh + ":" + parts[1];
            } else if (offsetRaw.matches("[+-]\\d{2}$")) {
                offsetNormalized = offsetRaw.substring(0,1) + offsetRaw.substring(1) + ":00";
            } else {
                // fallback: intentar agregar :00
                offsetNormalized = offsetRaw.replaceAll("^(\\+|-)(\\d{1,2})$", "$1$2:00");
            }
            // quitar la porción GMT del texto antes de parsear la fecha
            texto = texto.substring(0, m.start()).trim();
        }
    
        // 5) Intentar parsear la parte fecha+hora (varios patrones comunes)
        DateTimeFormatter[] patrones = new DateTimeFormatter[] {
            DateTimeFormatter.ofPattern("yyyy/MM/dd H:mm:ss a", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("yyyy/MM/dd h:mm:ss a", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("yyyy/MM/dd H:mm:ss", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("yyyy-MM-dd H:mm:ss", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd/MM/yyyy H:mm:ss", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd/MM/yyyy h:mm:ss a", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MM/dd/yyyy H:mm:ss", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("yyyy/MM/dd H:mm", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("yyyy/MM/dd h:mm a", Locale.ENGLISH)
        };
    
        LocalDateTime parsedDate = null;
        for (DateTimeFormatter f : patrones) {
            try {
                parsedDate = LocalDateTime.parse(texto, f);
                break;
            } catch (Exception ignored) { }
        }
    
        // Si no pudimos parsear como LocalDateTime, intentar parsear con ZonedDateTime con patrones que incluyan AM/PM
        if (parsedDate == null && offsetNormalized == null) {
            // intentar parsear sin AM/PM como LocalDateTime con formato alternativo
            try {
                DateTimeFormatter alt = DateTimeFormatter.ofPattern("yyyy/MM/dd H:mm:ss", Locale.ENGLISH);
                parsedDate = LocalDateTime.parse(texto, alt);
            } catch (Exception ignored) {}
        }
    
        if (parsedDate == null && offsetNormalized != null) {
            // Si tenemos offset y no pudimos parsear con los patrones, intentar parsear con patrón que incluya AM/PM
            try {
                DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy/MM/dd h:mm:ss a", Locale.ENGLISH);
                parsedDate = LocalDateTime.parse(texto, f);
            } catch (Exception ignored) {}
        }
    
        if (parsedDate == null) {
            // último intento: extraer sólo fecha y hora con regex y try-catch general
            System.out.println("No se pudo parsear la fecha parcial: '" + texto + "'");
            return null;
        }
    
        // 6) Si hay offset, crear OffsetDateTime y convertir a LocalDateTime en zona del sistema (o UTC si prefieres)
        if (offsetNormalized != null) {
            try {
                ZoneOffset zo = ZoneOffset.of(offsetNormalized); // ej "-05:00"
                OffsetDateTime odt = parsedDate.atOffset(zo);
                // Convertir a la zona del sistema (si quieres UTC, usa ZoneOffset.UTC)
                ZonedDateTime zdtSystem = odt.atZoneSameInstant(ZoneId.systemDefault());
                return zdtSystem.toLocalDateTime();
            } catch (Exception e) {
                System.out.println("Error aplicando offset: " + offsetNormalized + " -> " + e.getMessage());
                return parsedDate; // fallback: devolver la fecha sin offset
            }
        }
    
        // Si no hay offset, devolver el LocalDateTime parseado
        return parsedDate;
    }
    
}
