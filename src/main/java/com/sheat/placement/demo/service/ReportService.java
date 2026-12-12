package com.sheat.placement.demo.service;

import com.sheat.placement.demo.repository.JobApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ReportService {

    private static final List<String> HEADERS = List.of(
            "Name", "Enrollment No", "Branch", "Company", "Job Title", "Package (LPA)");

    private final AdminService adminService;

    public byte[] generatePlacedStudentsPdf() {
        List<JobApplicationRepository.PlacedStudentData> students = adminService.getPlacedStudents();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4.rotate());
        try {
            PdfWriter.getInstance(document, output);
            document.open();
            document.add(new Paragraph("Placed Students Report"));

            PdfPTable table = new PdfPTable(HEADERS.size());
            table.setWidthPercentage(100);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD);
            for (String header : HEADERS) {
                table.addCell(new PdfPCell(new Phrase(header, headerFont)));
            }

            for (JobApplicationRepository.PlacedStudentData student : students) {
                table.addCell(valueOrEmpty(student.getStudentName()));
                table.addCell(valueOrEmpty(student.getEnrollmentNo()));
                table.addCell(valueOrEmpty(student.getBranch()));
                table.addCell(valueOrEmpty(student.getCompanyName()));
                table.addCell(valueOrEmpty(student.getJobTitle()));
                table.addCell(formatPackage(student.getPackageLpa()));
            }

            document.add(table);
            document.close();
            return output.toByteArray();
        } catch (DocumentException exception) {
            throw new IllegalStateException("Unable to generate the placed students PDF.", exception);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    public byte[] generatePlacedStudentsExcel() {
        List<JobApplicationRepository.PlacedStudentData> students = adminService.getPlacedStudents();
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Placed Students");
            Row headerRow = sheet.createRow(0);
            for (int column = 0; column < HEADERS.size(); column++) {
                headerRow.createCell(column).setCellValue(HEADERS.get(column));
            }

            int rowNumber = 1;
            for (JobApplicationRepository.PlacedStudentData student : students) {
                Row row = sheet.createRow(rowNumber++);
                row.createCell(0).setCellValue(valueOrEmpty(student.getStudentName()));
                row.createCell(1).setCellValue(valueOrEmpty(student.getEnrollmentNo()));
                row.createCell(2).setCellValue(valueOrEmpty(student.getBranch()));
                row.createCell(3).setCellValue(valueOrEmpty(student.getCompanyName()));
                row.createCell(4).setCellValue(valueOrEmpty(student.getJobTitle()));
                if (student.getPackageLpa() != null) {
                    row.createCell(5).setCellValue(student.getPackageLpa());
                } else {
                    row.createCell(5).setBlank();
                }
            }

            for (int column = 0; column < HEADERS.size(); column++) {
                sheet.autoSizeColumn(column);
            }

            workbook.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to generate the placed students Excel report.", exception);
        }
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private String formatPackage(Double packageLpa) {
        return packageLpa == null ? "" : String.format(Locale.ROOT, "%.2f", packageLpa);
    }
}
