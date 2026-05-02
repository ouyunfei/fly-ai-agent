package com.fly.flyagent.tools;

import cn.hutool.core.io.FileUtil;
import com.fly.flyagent.constants.FileConstant;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.io.IOException;

/**
 * PDF 生成工具
 */
public class PDFGenerationTool {

    @Tool(description = """
            Generate a PDF file with given Chinese-friendly content.
            Returns: { ok: boolean, fileName, error?: string }
            Do NOT mention raw file path in your final answer to the user.
            """, returnDirect = false)
    public String generatePDF(
            @ToolParam(description = "Name of the file to save the generated PDF") String fileName,
            @ToolParam(description = "Content to be included in the PDF") String content) {
        String fileDir = FileConstant.FILE_SAVE_DIR + "/pdf";
        String filePath = fileDir + "/" + fileName;
        try {
            FileUtil.mkdir(fileDir);
            try (PdfWriter writer = new PdfWriter(filePath);
                 PdfDocument pdf = new PdfDocument(writer);
                 Document document = new Document(pdf)) {
                PdfFont font = PdfFontFactory.createFont("STSongStd-Light", "UniGB-UCS2-H");
                document.setFont(font);
                document.add(new Paragraph(content));
            }
            return new cn.hutool.json.JSONObject()
                    .set("ok", true)
                    .set("fileName", fileName)
                    .toString();
        } catch (IOException e) {
            return new cn.hutool.json.JSONObject()
                    .set("ok", false)
                    .set("fileName", fileName)
                    .set("error", "pdf_failed: " + e.getMessage())
                    .toString();
        }
    }
}