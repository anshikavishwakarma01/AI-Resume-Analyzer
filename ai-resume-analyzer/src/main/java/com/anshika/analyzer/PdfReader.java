package com.anshika.analyzer;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.ByteArrayInputStream;
import java.io.IOException;

/**
 * Extracts text from PDF files using Apache PDFBox.
 */
public class PdfReader {

    public static String extractText(byte[] pdfBytes) throws IOException {

        PDDocument document = PDDocument.load(new ByteArrayInputStream(pdfBytes));

        try {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);

        } finally {
            document.close(); // Always close the document to prevent memory leaks.
        }
    }
}