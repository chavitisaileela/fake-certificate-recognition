package com.example.myspringbootproject;
import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.File;
import java.io.IOException;
import java.util.*;

@RestController
public class CertController {
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> upload(@RequestPart("file") MultipartFile file) throws IOException {

        File temp = File.createTempFile("cert-", file.getOriginalFilename());
        file.transferTo(temp);

        String text = runOCR(temp);

        Map<String, Object> result = new HashMap<>();
        result.put("extractedText", text);

        List<String> warnings = new ArrayList<>();
        String lower = text.toLowerCase();

        String[] suspicious = {"sample", "specimen", "copy", "void", "not valid", "draft", "fake"};
        for (String s : suspicious) {
            if (lower.contains(s)) warnings.add("Suspicious word found: " + s);
        }

        String[] expected = {"certificate", "name", "date", "issued", "signature", "registration"};
        int found = 0;
        for (String e : expected) {
            if (lower.contains(e)) found++;
        }

        if (found < 2) warnings.add("Not enough expected fields found (only found " + found + ").");
        if (text.trim().length() < 20) warnings.add("Very little text extracted (poor quality image or empty).");

        String verdict = warnings.isEmpty() ? "Likely Genuine" : "Likely Fake";

        result.put("warnings", warnings);
        result.put("verdict", verdict);

        temp.delete();

        return ResponseEntity.ok(result);
    }

    private String runOCR(File img) {
        ITesseract tesseract = new Tesseract();

        try {
            // CRITICAL: Explicitly set the path to your E: drive installation
            tesseract.setDatapath("E:\\Program Files\\Tesseract-OCR\\tessdata");
            tesseract.setLanguage("eng");

            return tesseract.doOCR(img);
        } catch (TesseractException e) {
            return "OCR ERROR: Failed to process image. Details: " + e.getMessage();
        }
    }
}
