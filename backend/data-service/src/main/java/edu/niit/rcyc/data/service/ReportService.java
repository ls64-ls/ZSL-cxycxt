package edu.niit.rcyc.data.service;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import edu.niit.rcyc.data.common.BizException;
import edu.niit.rcyc.data.dto.DashboardStats;
import edu.niit.rcyc.data.dto.MonthCount;
import edu.niit.rcyc.data.dto.NameCount;
import lombok.RequiredArgsConstructor;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * 年度分析报告导出：Word（Apache POI）、PDF（iText7，STSong-Light 中文字体）、Excel（EasyExcel）。
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportService.class);

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String TITLE = "长三角软件服务业人才需求年度分析报告";

    private final StatsService statsService;

    public byte[] buildDocx(int year) {
        DashboardStats stats = load(year);
        try (XWPFDocument document = new XWPFDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            addTitle(document, TITLE + "（" + year + "）");
            addLine(document, "生成时间：" + LocalDateTime.now().format(STAMP));

            addHeading(document, "一、数据概览");
            addLine(document, "当年岗位样本总数：" + stats.getTotalCount() + " 条");
            addLine(document, "覆盖企业数量：" + stats.getCompanyCount() + " 家");
            addLine(document, "平均月薪：" + salaryText(stats.getSalaryAvg()) + " 元");
            if (stats.getTotalCount() == 0) {
                addLine(document, "暂无数据");
            }

            addHeading(document, "二、区域分布");
            addDocxTable(document, new String[]{"区域", "岗位数", "占比"}, regionRows(stats));

            addHeading(document, "三、Top10 技能");
            addDocxTable(document, new String[]{"排名", "技能", "岗位数"}, skillRows(stats));

            addHeading(document, "四、月度趋势");
            addDocxTable(document, new String[]{"月份", "岗位数"}, trendRows(stats));

            addHeading(document, "五、结论与建议");
            addConclusion(document, stats);

            document.write(output);
            return output.toByteArray();
        } catch (IOException e) {
            log.error("生成 Word 年报失败: year={}", year, e);
            throw new BizException(500, "生成 Word 年报失败: " + e.getMessage(), e);
        }
    }

    public byte[] buildPdf(int year) {
        DashboardStats stats = load(year);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            PdfWriter writer = new PdfWriter(output);
            PdfDocument pdfDocument = new PdfDocument(writer);
            Document document = new Document(pdfDocument, com.itextpdf.kernel.geom.PageSize.A4);
            PdfFont font = PdfFontFactory.createFont("STSong-Light", "UniGB-UCS2-H",
                    PdfFontFactory.EmbeddingStrategy.PREFER_NOT_EMBEDDED);

            Paragraph title = new Paragraph(TITLE + "（" + year + "）").setFont(font).setFontSize(18)
                    .setBold().setTextAlignment(TextAlignment.CENTER);
            document.add(title);
            document.add(new Paragraph("生成时间：" + LocalDateTime.now().format(STAMP)).setFont(font));

            document.add(new Paragraph("一、数据概览").setFont(font).setFontSize(14).setBold());
            document.add(new Paragraph("当年岗位样本总数：" + stats.getTotalCount() + " 条").setFont(font));
            document.add(new Paragraph("覆盖企业数量：" + stats.getCompanyCount() + " 家").setFont(font));
            document.add(new Paragraph("平均月薪：" + salaryText(stats.getSalaryAvg()) + " 元").setFont(font));
            if (stats.getTotalCount() == 0) {
                document.add(new Paragraph("暂无数据").setFont(font));
            }

            document.add(new Paragraph("二、区域分布").setFont(font).setFontSize(14).setBold());
            addPdfTable(document, font, new String[]{"区域", "岗位数", "占比"}, regionRows(stats));

            document.add(new Paragraph("三、Top10 技能").setFont(font).setFontSize(14).setBold());
            addPdfTable(document, font, new String[]{"排名", "技能", "岗位数"}, skillRows(stats));

            document.add(new Paragraph("四、月度趋势").setFont(font).setFontSize(14).setBold());
            addPdfTable(document, font, new String[]{"月份", "岗位数"}, trendRows(stats));

            document.add(new Paragraph("五、结论与建议").setFont(font).setFontSize(14).setBold());
            for (String conclusion : conclusions(stats)) {
                document.add(new Paragraph(conclusion).setFont(font));
            }
            document.close();
            return output.toByteArray();
        } catch (Exception e) {
            log.error("生成 PDF 年报失败: year={}", year, e);
            throw new BizException(500, "生成 PDF 年报失败: " + e.getMessage(), e);
        }
    }

    public byte[] buildExcel(int year) {
        DashboardStats stats = load(year);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ExcelWriter writer = EasyExcel.write(output).build();
        try {
            writer.write(toList(overviewRows(stats)), EasyExcel.writerSheet(0, "概览")
                    .head(head("指标", "数值")).build());
            writer.write(toList(regionRows(stats)), EasyExcel.writerSheet(1, "区域分布")
                    .head(head("区域", "岗位数", "占比")).build());
            writer.write(toList(skillRows(stats)), EasyExcel.writerSheet(2, "Top10技能")
                    .head(head("排名", "技能", "岗位数")).build());
            writer.write(toList(trendRows(stats)), EasyExcel.writerSheet(3, "月度趋势")
                    .head(head("月份", "岗位数")).build());
        } catch (Exception e) {
            log.error("生成统计 Excel 失败: year={}", year, e);
            throw new BizException(500, "生成统计 Excel 失败: " + e.getMessage(), e);
        } finally {
            writer.finish();
        }
        return output.toByteArray();
    }

    private DashboardStats load(int year) {
        return statsService.dashboard(null, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
    }

    private static List<List<String>> toList(List<String[]> rows) {
        List<List<String>> result = new ArrayList<List<String>>(rows.size());
        for (String[] row : rows) {
            result.add(Arrays.asList(row));
        }
        return result;
    }

    private List<String[]> overviewRows(DashboardStats stats) {
        List<String[]> rows = new ArrayList<String[]>();
        rows.add(new String[]{"岗位样本总数", String.valueOf(stats.getTotalCount())});
        rows.add(new String[]{"覆盖企业数量", String.valueOf(stats.getCompanyCount())});
        rows.add(new String[]{"平均月薪（元）", salaryText(stats.getSalaryAvg())});
        return rows;
    }

    private List<String[]> regionRows(DashboardStats stats) {
        List<String[]> rows = new ArrayList<String[]>();
        for (NameCount item : stats.getRegionDistribution()) {
            rows.add(new String[]{item.getName(), String.valueOf(item.getCount()), percent(item.getCount(), stats)});
        }
        return rows;
    }

    private List<String[]> skillRows(DashboardStats stats) {
        List<String[]> rows = new ArrayList<String[]>();
        int index = 1;
        for (NameCount item : stats.getTopSkills()) {
            rows.add(new String[]{String.valueOf(index++), item.getName(), String.valueOf(item.getCount())});
        }
        return rows;
    }

    private List<String[]> trendRows(DashboardStats stats) {
        List<String[]> rows = new ArrayList<String[]>();
        for (MonthCount item : stats.getTrend()) {
            rows.add(new String[]{item.getMonth(), String.valueOf(item.getCount())});
        }
        return rows;
    }

    private List<String> conclusions(DashboardStats stats) {
        List<String> lines = new ArrayList<String>();
        if (stats.getTotalCount() == 0) {
            lines.add("暂无数据，建议先导入岗位样本后再生成分析结论。");
            return lines;
        }
        String skills = stats.getTopSkills().stream().limit(3)
                .map(NameCount::getName).collect(Collectors.joining("、"));
        String regions = stats.getRegionDistribution().stream().limit(3)
                .map(item -> item.getName() + "（" + item.getCount() + " 条）")
                .collect(Collectors.joining("、"));
        lines.add("1. 需求热点：" + (skills.isEmpty() ? "暂无数据" : skills)
                + " 等技能出现频次最高，建议在软件工程专业课程与实训中加强对应能力培养。");
        lines.add("2. 区域结构：" + (regions.isEmpty() ? "暂无数据" : regions)
                + "，建议结合区域产业布局安排学生的实习与就业引导。");
        lines.add("3. 薪资水平：样本平均月薪约 " + salaryText(stats.getSalaryAvg())
                + " 元，可作为人才培养规格与就业指导的参考依据。");
        lines.add("4. 建议每年更新岗位样本并复算本报告，形成专业动态调整的闭环依据。");
        return lines;
    }

    private void addConclusion(XWPFDocument document, DashboardStats stats) {
        for (String line : conclusions(stats)) {
            addLine(document, line);
        }
    }

    private void addTitle(XWPFDocument document, String text) {
        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setAlignment(ParagraphAlignment.CENTER);
        XWPFRun run = paragraph.createRun();
        run.setText(text);
        run.setBold(true);
        run.setFontSize(20);
        run.setFontFamily("宋体");
    }

    private void addHeading(XWPFDocument document, String text) {
        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setSpacingBefore(200);
        XWPFRun run = paragraph.createRun();
        run.setText(text);
        run.setBold(true);
        run.setFontSize(14);
        run.setFontFamily("宋体");
    }

    private void addLine(XWPFDocument document, String text) {
        XWPFParagraph paragraph = document.createParagraph();
        XWPFRun run = paragraph.createRun();
        run.setText(text);
        run.setFontSize(11);
        run.setFontFamily("宋体");
    }

    private void addDocxTable(XWPFDocument document, String[] header, List<String[]> rows) {
        if (rows.isEmpty()) {
            addLine(document, "暂无数据");
            return;
        }
        XWPFTable table = document.createTable(rows.size() + 1, header.length);
        for (int column = 0; column < header.length; column++) {
            setCellText(table.getRow(0).getCell(column), header[column], true);
        }
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
            String[] values = rows.get(rowIndex);
            for (int column = 0; column < values.length; column++) {
                setCellText(table.getRow(rowIndex + 1).getCell(column), values[column], false);
            }
        }
    }

    private void setCellText(XWPFTableCell cell, String text, boolean bold) {
        cell.setText(text);
        XWPFParagraph paragraph = cell.getParagraphs().get(0);
        if (paragraph.getRuns().isEmpty()) {
            paragraph.createRun();
        }
        XWPFRun run = paragraph.getRuns().get(0);
        run.setBold(bold);
        run.setFontFamily("宋体");
        run.setFontSize(10);
    }

    private void addPdfTable(Document document, PdfFont font, String[] header, List<String[]> rows) {
        if (rows.isEmpty()) {
            document.add(new Paragraph("暂无数据").setFont(font));
            return;
        }
        Table table = new Table(header.length).useAllAvailableWidth();
        for (String name : header) {
            table.addHeaderCell(new Cell().add(new Paragraph(name).setFont(font).setBold()));
        }
        for (String[] values : rows) {
            for (String value : values) {
                table.addCell(new Cell().add(new Paragraph(value).setFont(font)));
            }
        }
        document.add(table);
    }

    private List<List<String>> head(String... names) {
        List<List<String>> head = new ArrayList<List<String>>();
        for (String name : names) {
            head.add(Collections.singletonList(name));
        }
        return head;
    }

    private String percent(long count, DashboardStats stats) {
        if (stats.getTotalCount() == 0) {
            return "0.0%";
        }
        return String.format(Locale.ROOT, "%.1f%%", count * 100.0D / stats.getTotalCount());
    }

    private String salaryText(double salary) {
        return String.format(Locale.ROOT, "%.0f", salary);
    }
}
