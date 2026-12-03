package com.example.demo.dto;

public record UploadedDocument(String fileName, String contentType, byte[] data) {
}
