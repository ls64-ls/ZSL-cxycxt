package edu.niit.rcyc.curriculum.service;

import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.properties.TextAlignment;
import edu.niit.rcyc.curriculum.common.AdviceStateMachine;
import edu.niit.rcyc.curriculum.entity.MajorAdjustmentAdvice;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 专业调整建议报告导出（AC-BIZ-03）。
 */
@Service
public class AdviceExportService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String REPORT_TITLE = "专业调整建议报告";

    public byte[] toWord(List<MajorAdjustmentAdvice> advices, LocalDateTime generatedAt) throws IOException {
        try (XWPFDocument document = new XWPFDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            addWordParagraph(document, REPORT_TITLE, 18, true, ParagraphAlignment.CENTER);
            addWordParagraph(document, "生成时间：" + TIME_FORMATTER.format(generatedAt),
                    10, false, ParagraphAlignment.CENTER);
            addWordParagraph(document, "建议总数：" + advices.size() + statusSummary(advices),
                    10, false, ParagraphAlignment.LEFT);

            int index = 1;
            for (MajorAdjustmentAdvice advice : advices) {
                addWordParagraph(document, index + ". " + safe(advice.getTitle()),
                        14, true, ParagraphAlignment.LEFT);
                addWordParagraph(document, "提交人：" + submitterText(advice)
                                + "    状态：" + statusLabel(advice.getStatus()),
                        10, false, ParagraphAlignment.LEFT);
                if (advice.getApproverId() != null || advice.getApprovedAt() != null) {
                    addWordParagraph(document, "审批人：" + approverText(advice)
                                    + "    审批时间：" + timeText(advice.getApprovedAt()),
                            10, false, ParagraphAlignment.LEFT);
                }
                addWordParagraph(document, "内容：" + safe(advice.getContent()),
                        11, false, ParagraphAlignment.LEFT);
                addWordParagraph(document, "审批意见：" + safe(advice.getComment()),
                        10, false, ParagraphAlignment.LEFT);
                index++;
            }
            document.write(out);
            return out.toByteArray();
        }
    }

    public byte[] toPdf(List<MajorAdjustmentAdvice> advices, LocalDateTime generatedAt) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(out);
        PdfDocument pdfDocument = new PdfDocument(writer);
        Document document = new Document(pdfDocument);
        PdfFont font = PdfFontFactory.createFont("STSong-Light", "UniGB-UCS2-H",
                PdfFontFactory.EmbeddingStrategy.PREFER_NOT_EMBEDDED);
        document.setFont(font);

        document.add(new Paragraph(REPORT_TITLE)
                .setFont(font).setFontSize(18).setBold().setTextAlignment(TextAlignment.CENTER));
        document.add(new Paragraph("生成时间：" + TIME_FORMATTER.format(generatedAt))
                .setFont(font).setFontSize(10).setTextAlignment(TextAlignment.CENTER));
        document.add(new Paragraph("建议总数：" + advices.size() + statusSummary(advices))
                .setFont(font).setFontSize(10));

        int index = 1;
        for (MajorAdjustmentAdvice advice : advices) {
            document.add(new Paragraph(index + ". " + safe(advice.getTitle()))
                    .setFont(font).setFontSize(14).setBold());
            document.add(new Paragraph("提交人：" + submitterText(advice)
                    + "    状态：" + statusLabel(advice.getStatus()))
                    .setFont(font).setFontSize(10));
            if (advice.getApproverId() != null || advice.getApprovedAt() != null) {
                document.add(new Paragraph("审批人：" + approverText(advice)
                        + "    审批时间：" + timeText(advice.getApprovedAt()))
                        .setFont(font).setFontSize(10));
            }
            document.add(new Paragraph("内容：" + safe(advice.getContent()))
                    .setFont(font).setFontSize(11));
            document.add(new Paragraph("审批意见：" + safe(advice.getComment()))
                    .setFont(font).setFontSize(10));
            index++;
        }
        document.close();
        return out.toByteArray();
    }

    private void addWordParagraph(XWPFDocument document, String text, int fontSize, boolean bold,
                                  ParagraphAlignment alignment) {
        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setAlignment(alignment);
        XWPFRun run = paragraph.createRun();
        run.setFontFamily("宋体");
        run.setFontSize(fontSize);
        run.setBold(bold);
        run.setText(text);
    }

    private String statusSummary(List<MajorAdjustmentAdvice> advices) {
        int pending = 0;
        int approved = 0;
        int rejected = 0;
        for (MajorAdjustmentAdvice advice : advices) {
            if (AdviceStateMachine.PENDING.equals(advice.getStatus())) {
                pending++;
            } else if (AdviceStateMachine.APPROVED.equals(advice.getStatus())) {
                approved++;
            } else if (AdviceStateMachine.REJECTED.equals(advice.getStatus())) {
                rejected++;
            }
        }
        return "（待审批 " + pending + "，已通过 " + approved + "，已驳回 " + rejected + "）";
    }

    private String submitterText(MajorAdjustmentAdvice advice) {
        String name = advice.getSubmitterName() == null ? "未知" : advice.getSubmitterName();
        return advice.getSubmitterId() == null ? name : name + "（ID " + advice.getSubmitterId() + "）";
    }

    private String approverText(MajorAdjustmentAdvice advice) {
        String name = advice.getApproverName() == null ? "未知" : advice.getApproverName();
        return advice.getApproverId() == null ? name : name + "（ID " + advice.getApproverId() + "）";
    }

    private String timeText(LocalDateTime time) {
        return time == null ? "-" : TIME_FORMATTER.format(time);
    }

    private String statusLabel(String status) {
        if (AdviceStateMachine.PENDING.equals(status)) {
            return "待审批";
        }
        if (AdviceStateMachine.APPROVED.equals(status)) {
            return "已通过";
        }
        if (AdviceStateMachine.REJECTED.equals(status)) {
            return "已驳回";
        }
        return status == null ? "-" : status;
    }

    private String safe(String text) {
        return text == null ? "" : text;
    }
}
