package com.scm.contract.service.impl;

import com.scm.common.exception.BusinessException;
import com.scm.common.response.ResultCode;
import com.scm.contract.service.ContractTextExtractor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

@Service
public class ContractTextExtractorImpl implements ContractTextExtractor {

    @Override
    public String extractText(String fileUrl) {
        if (!StringUtils.hasText(fileUrl)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "当前合同未关联上传文件，无法自动解析正文");
        }

        Path filePath = resolvePath(fileUrl);
        if (!Files.exists(filePath)) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "合同文件不存在或已被移除，无法自动解析正文");
        }

        String extension = extensionOf(filePath.getFileName().toString());
        try {
            return switch (extension) {
                case "pdf" -> normalize(readPdf(filePath));
                case "docx" -> normalize(readDocx(filePath));
                case "doc" -> normalize(readDoc(filePath));
                default -> throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "当前合同文件格式不支持自动正文解析");
            };
        } catch (IOException ex) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR.getCode(), "合同文件正文解析失败，请稍后再试");
        }
    }

    private Path resolvePath(String fileUrl) {
        String normalized = fileUrl.replace("\\", "/").trim();
        if (normalized.startsWith("/uploads/")) {
            normalized = normalized.substring(1);
        }
        return Paths.get(System.getProperty("user.dir")).resolve(normalized).normalize();
    }

    private String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String readPdf(Path filePath) throws IOException {
        try (PDDocument document = PDDocument.load(filePath.toFile())) {
            return new PDFTextStripper().getText(document);
        }
    }

    private String readDocx(Path filePath) throws IOException {
        try (InputStream inputStream = Files.newInputStream(filePath);
             XWPFDocument document = new XWPFDocument(inputStream);
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }

    private String readDoc(Path filePath) throws IOException {
        try (InputStream inputStream = Files.newInputStream(filePath);
             HWPFDocument document = new HWPFDocument(inputStream);
             WordExtractor extractor = new WordExtractor(document)) {
            return extractor.getText();
        }
    }

    private String normalize(String text) {
        if (!StringUtils.hasText(text)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "合同文件未解析出可用正文，请检查文件内容或改为人工复核");
        }
        return text.replace("\u0000", "").replace("\r", "").trim();
    }
}
