package com.fris.begems.director;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Row.MissingCellPolicy;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

/**
 * Reads the "upload multiple directors from Excel" spreadsheet. Header names are matched
 * case- and punctuation-insensitively so a Company Secretary's own column wording ("Re-Election
 * Date", "re election date", "DOB"...) still lines up with the fields we need.
 */
final class DirectorBulkUploadParser {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final DateTimeFormatter[] DATE_FORMATS = {
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("d-M-yyyy"),
            DateTimeFormatter.ofPattern("M/d/yyyy"),
    };

    /** Spreadsheet header text (normalized: lowercased, letters/digits only) to the field it fills. */
    private static final Map<String, String> HEADER_ALIASES = Map.ofEntries(
            Map.entry("name", "name"),
            Map.entry("directorname", "name"),
            Map.entry("fullname", "name"),
            Map.entry("email", "email"),
            Map.entry("emailaddress", "email"),
            Map.entry("classification", "classification"),
            Map.entry("role", "classification"),
            Map.entry("directortype", "classification"),
            Map.entry("category", "classification"),
            Map.entry("appointmentdate", "appointmentDate"),
            Map.entry("dateappointed", "appointmentDate"),
            Map.entry("dateofappointment", "appointmentDate"),
            Map.entry("termexpirationdate", "termExpirationDate"),
            Map.entry("termenddate", "termExpirationDate"),
            Map.entry("termexpirydate", "termExpirationDate"),
            Map.entry("reelectiondate", "reElectionDate"),
            Map.entry("dateofbirth", "dateOfBirth"),
            Map.entry("dob", "dateOfBirth"),
            Map.entry("phone", "phone"),
            Map.entry("phonenumber", "phone"),
            Map.entry("mobile", "phone"),
            Map.entry("address", "address"),
            Map.entry("profession", "profession"),
            Map.entry("qualification", "qualification"),
            Map.entry("qualificationeducation", "qualification"),
            Map.entry("education", "qualification"),
            Map.entry("experience", "experience"));

    private static final Map<String, DirectorClassification> CLASSIFICATION_ALIASES = Map.of(
            "CEOMD", DirectorClassification.MD_CEO,
            "CEO", DirectorClassification.MD_CEO,
            "MD", DirectorClassification.MD_CEO,
            "ED", DirectorClassification.EXECUTIVE_DIRECTOR,
            "NED", DirectorClassification.NON_EXECUTIVE_DIRECTOR,
            "INED", DirectorClassification.INDEPENDENT_NON_EXECUTIVE_DIRECTOR,
            "CHAIR", DirectorClassification.CHAIRMAN);

    record ParsedRow(
            int rowNumber,
            String error,
            String name,
            String email,
            DirectorClassification classification,
            LocalDate appointmentDate,
            LocalDate termExpirationDate,
            LocalDate reElectionDate,
            LocalDate dateOfBirth,
            String phone,
            String address,
            String profession,
            String qualification,
            String experience) implements DirectorProfile {
    }

    /** Thrown for problems with the file as a whole, before any row can be read. */
    static final class InvalidWorkbookException extends RuntimeException {
        InvalidWorkbookException(String message) {
            super(message);
        }
    }

    List<ParsedRow> parse(InputStream in) throws IOException {
        try (Workbook workbook = WorkbookFactory.create(in)) {
            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            if (headerRow == null) {
                throw new InvalidWorkbookException(
                        "This file has no header row. Download the template and keep its first row.");
            }

            Map<String, Integer> columns = indexHeaders(headerRow);
            List<String> missing = new ArrayList<>();
            if (!columns.containsKey("name")) missing.add("Name");
            if (!columns.containsKey("email")) missing.add("Email");
            if (!columns.containsKey("classification")) missing.add("Classification");
            if (!missing.isEmpty()) {
                throw new InvalidWorkbookException(
                        "Missing required column(s): " + String.join(", ", missing)
                                + ". Download the template for the expected headers.");
            }

            DataFormatter formatter = new DataFormatter();
            List<ParsedRow> rows = new ArrayList<>();
            for (int i = headerRow.getRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                ParsedRow parsed = parseRow(row, i + 1, columns, formatter);
                if (parsed != null) {
                    rows.add(parsed);
                }
            }
            return rows;
        }
    }

    private Map<String, Integer> indexHeaders(Row headerRow) {
        Map<String, Integer> columns = new HashMap<>();
        DataFormatter formatter = new DataFormatter();
        for (Cell cell : headerRow) {
            String normalized = normalize(formatter.formatCellValue(cell));
            String field = HEADER_ALIASES.get(normalized);
            if (field != null) {
                columns.putIfAbsent(field, cell.getColumnIndex());
            }
        }
        return columns;
    }

    /** Returns null for a row that is entirely blank (trailing rows left over in the sheet). */
    private ParsedRow parseRow(Row row, int rowNumber, Map<String, Integer> columns, DataFormatter formatter) {
        String name = cellString(row, columns.get("name"), formatter);
        String email = cellString(row, columns.get("email"), formatter);
        String classificationRaw = cellString(row, columns.get("classification"), formatter);

        String phone = blankToNull(cellString(row, columns.get("phone"), formatter));
        String address = blankToNull(cellString(row, columns.get("address"), formatter));
        String profession = blankToNull(cellString(row, columns.get("profession"), formatter));
        String qualification = blankToNull(cellString(row, columns.get("qualification"), formatter));
        String experience = blankToNull(cellString(row, columns.get("experience"), formatter));
        LocalDate appointmentDate = cellDate(row, columns.get("appointmentDate"), formatter);
        LocalDate termExpirationDate = cellDate(row, columns.get("termExpirationDate"), formatter);
        LocalDate reElectionDate = cellDate(row, columns.get("reElectionDate"), formatter);
        LocalDate dateOfBirth = cellDate(row, columns.get("dateOfBirth"), formatter);

        boolean blankRow = name.isEmpty() && email.isEmpty() && classificationRaw.isEmpty() && phone == null
                && address == null && profession == null && qualification == null && experience == null
                && appointmentDate == null && termExpirationDate == null && reElectionDate == null
                && dateOfBirth == null;
        if (blankRow) {
            return null;
        }

        List<String> problems = new ArrayList<>();
        if (name.isEmpty()) {
            problems.add("name is required");
        }
        if (email.isEmpty()) {
            problems.add("email is required");
        } else if (!EMAIL_PATTERN.matcher(email).matches()) {
            problems.add("email \"" + email + "\" looks invalid");
        }
        DirectorClassification classification = null;
        if (classificationRaw.isEmpty()) {
            problems.add("classification is required");
        } else {
            classification = resolveClassification(classificationRaw);
            if (classification == null) {
                problems.add("classification \"" + classificationRaw + "\" is not recognized");
            }
        }

        String error = problems.isEmpty() ? null : String.join("; ", problems);
        return new ParsedRow(rowNumber, error, name, email, classification, appointmentDate, termExpirationDate,
                reElectionDate, dateOfBirth, phone, address, profession, qualification, experience);
    }

    private DirectorClassification resolveClassification(String raw) {
        String normalized = normalize(raw).toUpperCase(Locale.ROOT);
        try {
            return DirectorClassification.valueOf(raw.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z]+", "_")
                    .replaceAll("^_+|_+$", ""));
        } catch (IllegalArgumentException ignored) {
            return CLASSIFICATION_ALIASES.get(normalized);
        }
    }

    private String cellString(Row row, Integer colIndex, DataFormatter formatter) {
        if (colIndex == null) {
            return "";
        }
        Cell cell = row.getCell(colIndex, MissingCellPolicy.RETURN_BLANK_AS_NULL);
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }

    private LocalDate cellDate(Row row, Integer colIndex, DataFormatter formatter) {
        if (colIndex == null) {
            return null;
        }
        Cell cell = row.getCell(colIndex, MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) {
            return null;
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate();
        }
        String raw = formatter.formatCellValue(cell).trim();
        if (raw.isEmpty()) {
            return null;
        }
        for (DateTimeFormatter format : DATE_FORMATS) {
            try {
                return LocalDate.parse(raw, format);
            } catch (DateTimeParseException ignored) {
                // try the next format; an unparseable date is left blank rather than failing the row
            }
        }
        return null;
    }

    private static String blankToNull(String value) {
        return value.isEmpty() ? null : value;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private static final String[] TEMPLATE_HEADERS = {
            "Name", "Email", "Classification", "Appointment Date", "Term Expiration Date", "Re-Election Date",
            "Date of Birth", "Phone", "Address", "Profession", "Qualification", "Experience",
    };

    private static final String[] TEMPLATE_EXAMPLE_ROW = {
            "Jane Doe", "jane.doe@example.com", "Non-Executive Director", "2023-01-15", "", "", "1975-05-20",
            "+234 800 000 0000", "", "", "", "",
    };

    /** An .xlsx with the headers {@link #parse} recognizes, plus one example row. */
    static byte[] buildTemplate() throws IOException {
        try (org.apache.poi.ss.usermodel.Workbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
                java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Directors");
            org.apache.poi.ss.usermodel.CellStyle headerStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            Row header = sheet.createRow(0);
            for (int i = 0; i < TEMPLATE_HEADERS.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(TEMPLATE_HEADERS[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 20 * 256);
            }

            Row example = sheet.createRow(1);
            for (int i = 0; i < TEMPLATE_EXAMPLE_ROW.length; i++) {
                example.createCell(i).setCellValue(TEMPLATE_EXAMPLE_ROW[i]);
            }

            workbook.write(out);
            return out.toByteArray();
        }
    }
}
