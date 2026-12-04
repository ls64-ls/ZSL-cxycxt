package edu.niit.rcyc.data.dto;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.util.Map;

/**
 * 导入模板行（列名映射见 spec AC-DATA-01）。
 */
@Data
@ExcelIgnoreUnannotated
public class JobImportRow {

    @ExcelProperty("公司名称")
    private String companyName;

    @ExcelProperty("公司简介")
    private String companyIntro;

    @ExcelProperty("公司规模")
    private String companyScale;

    @ExcelProperty("公司地址")
    private String companyAddress;

    @ExcelProperty("行业")
    private String industry;

    @ExcelProperty("工作地点")
    private String workLocation;

    @ExcelProperty("岗位")
    private String jobTitle;

    @ExcelProperty("职位状态")
    private String jobStatus;

    @ExcelProperty("职位描述")
    private String description;

    @ExcelProperty("待遇")
    private String salary;

    @ExcelProperty("经验")
    private String experience;

    @ExcelProperty("学历")
    private String education;

    @ExcelProperty("发布时间")
    private String publishTime;

    @ExcelProperty("采集时间")
    private String collectedTime;

    @ExcelProperty("日期")
    private String dateText;

    public static JobImportRow fromMap(Map<String, String> map) {
        JobImportRow row = new JobImportRow();
        row.setCompanyName(map.get("公司名称"));
        row.setCompanyIntro(map.get("公司简介"));
        row.setCompanyScale(map.get("公司规模"));
        row.setCompanyAddress(map.get("公司地址"));
        row.setIndustry(map.get("行业"));
        row.setWorkLocation(map.get("工作地点"));
        row.setJobTitle(map.get("岗位"));
        row.setJobStatus(map.get("职位状态"));
        row.setDescription(map.get("职位描述"));
        row.setSalary(map.get("待遇"));
        row.setExperience(map.get("经验"));
        row.setEducation(map.get("学历"));
        row.setPublishTime(map.get("发布时间"));
        row.setCollectedTime(map.get("采集时间"));
        row.setDateText(map.get("日期"));
        return row;
    }
}
