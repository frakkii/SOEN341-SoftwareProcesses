package com.example.demo.controller;

import com.example.demo.dto.UploadedDocument;
import com.example.demo.exception.ApplicationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class UploadedDocumentValidator {

    private static final int MAX_FILE_SIZE = 5 * 1024 * 1024;
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            ".pdf", "application/pdf",
            ".doc", "application/msword",
            ".docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    private UploadedDocumentValidator() {
    }

    static UploadedDocument validate(MultipartFile file, String label) {
        if (file == null || file.isEmpty()) {
            throw new ApplicationException("Uploaded file is empty.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ApplicationException(label + " must be 5 MB or smaller.");
        }

        String originalName = file.getOriginalFilename();
        String fileName = originalName == null ? "" : originalName.trim();
        if (fileName.isBlank()
                || fileName.length() > 255
                || fileName.contains("/")
                || fileName.contains("\\")
                || fileName.chars().anyMatch(Character::isISOControl)) {
            throw new ApplicationException("Invalid file name.");
        }

        String contentType = contentTypeFor(fileName);
        if (contentType == null) {
            throw new ApplicationException(label + " must be a PDF, DOC or DOCX file.");
        }

        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new ApplicationException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Error reading the uploaded file.", e);
        }

        if (!matchesFileType(fileName, data)) {
            throw new ApplicationException("File contents do not match the file extension.");
        }
        return new UploadedDocument(fileName, contentType, data);
    }

    private static boolean matchesFileType(String fileName, byte[] data) {
        String extension = fileName.substring(fileName.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        return switch (extension) {
            case ".pdf" -> startsWith(data, new byte[] { '%', 'P', 'D', 'F', '-' });
            case ".doc" -> startsWith(data, new byte[] {
                    (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0,
                    (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1
            });
            case ".docx" -> isDocx(data);
            default -> false;
        };
    }

    private static boolean startsWith(byte[] data, byte[] signature) {
        if (data.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if (data[i] != signature[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean isDocx(byte[] data) {
        boolean hasContentTypes = false;
        boolean hasDocument = false;
        int entryCount = 0;
        long uncompressedBytes = 0;
        byte[] buffer = new byte[4096];

        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(data))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                entryCount++;
                if (entryCount > 100) {
                    return false;
                }

                String name = entry.getName();
                hasContentTypes |= "[Content_Types].xml".equals(name);
                hasDocument |= "word/document.xml".equals(name);

                int bytesRead;
                while ((bytesRead = zip.read(buffer)) != -1) {
                    uncompressedBytes += bytesRead;
                    if (uncompressedBytes > 25 * 1024 * 1024) {
                        return false;
                    }
                }
                zip.closeEntry();
            }
        } catch (IOException e) {
            return false;
        }
        return hasContentTypes && hasDocument;
    }

    private static String contentTypeFor(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0) {
            return null;
        }
        return ALLOWED_TYPES.get(fileName.substring(dot).toLowerCase(Locale.ROOT));
    }
}
