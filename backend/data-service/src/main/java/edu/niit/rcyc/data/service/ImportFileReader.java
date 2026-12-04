package edu.niit.rcyc.data.service;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import edu.niit.rcyc.data.common.BizException;
import edu.niit.rcyc.data.dto.JobImportRow;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 读取 .xlsx/.xls（EasyExcel，读取全部 sheet）与 .csv（Commons CSV，UTF-8 去 BOM）。
 */
@Service
public class ImportFileReader {

    private static final Logger log = LoggerFactory.getLogger(ImportFileReader.class);

    public static class ImportRawRow {

        private final int rowNumber;

        private final JobImportRow row;

        public ImportRawRow(int rowNumber, JobImportRow row) {
            this.rowNumber = rowNumber;
            this.row = row;
        }

        public int getRowNumber() {
            return rowNumber;
        }

        public JobImportRow getRow() {
            return row;
        }
    }

    public List<ImportRawRow> read(String filePath) {
        String lower = filePath.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".csv")) {
            return readCsv(filePath);
        }
        if (lower.endsWith(".xlsx") || lower.endsWith(".xls")) {
            return readExcel(filePath);
        }
        throw new BizException(422, "不支持的文件类型，仅支持 .xlsx/.xls/.csv: " + filePath);
    }

    private List<ImportRawRow> readExcel(String filePath) {
        final List<ImportRawRow> rows = new ArrayList<ImportRawRow>();
        EasyExcel.read(filePath, JobImportRow.class, new AnalysisEventListener<JobImportRow>() {
            @Override
            public void invoke(JobImportRow data, AnalysisContext context) {
                int rowNumber = context.readRowHolder().getRowIndex() + 1;
                rows.add(new ImportRawRow(rowNumber, data));
            }

            @Override
            public void doAfterAllAnalysed(AnalysisContext context) {
                log.info("Excel 解析完成: 文件 {}, 数据行 {}", filePath, rows.size());
            }
        }).headRowNumber(1).doReadAll();
        return rows;
    }

    private List<ImportRawRow> readCsv(String filePath) {
        List<ImportRawRow> rows = new ArrayList<ImportRawRow>();
        CSVFormat format = CSVFormat.DEFAULT.withFirstRecordAsHeader()
                .withIgnoreEmptyLines(true)
                .withTrim();
        try (Reader reader = openUtf8WithoutBom(filePath);
             CSVParser parser = new CSVParser(reader, format)) {
            Map<String, Integer> headerMap = new HashMap<String, Integer>();
            for (Map.Entry<String, Integer> entry : parser.getHeaderMap().entrySet()) {
                String name = entry.getKey().replace("\uFEFF", "").trim();
                headerMap.put(name, entry.getValue());
            }
            for (CSVRecord record : parser) {
                Map<String, String> values = new HashMap<String, String>();
                for (Map.Entry<String, Integer> entry : headerMap.entrySet()) {
                    if (entry.getValue() < record.size()) {
                        values.put(entry.getKey(), record.get(entry.getValue()));
                    }
                }
                rows.add(new ImportRawRow((int) record.getRecordNumber() + 1, JobImportRow.fromMap(values)));
            }
            log.info("CSV 解析完成: 文件 {}, 数据行 {}", filePath, rows.size());
        } catch (IOException e) {
            log.error("CSV 文件读取失败: {}", filePath, e);
            throw new BizException(422, "CSV 文件读取失败: " + e.getMessage(), e);
        }
        return rows;
    }

    private Reader openUtf8WithoutBom(String filePath) throws IOException {
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(filePath), StandardCharsets.UTF_8));
        reader.mark(1);
        if (reader.read() != 0xFEFF) {
            reader.reset();
        }
        return reader;
    }
}
