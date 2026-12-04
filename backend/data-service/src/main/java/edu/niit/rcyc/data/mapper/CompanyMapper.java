package edu.niit.rcyc.data.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.niit.rcyc.data.entity.Company;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CompanyMapper extends BaseMapper<Company> {

    @Insert({"<script>",
            "INSERT INTO company (company_name, industry, scale, address, intro) VALUES",
            "<foreach collection='list' item='it' separator=','>",
            "(#{it.companyName}, #{it.industry}, #{it.scale}, #{it.address}, #{it.intro})",
            "</foreach>",
            "ON DUPLICATE KEY UPDATE",
            " industry = COALESCE(VALUES(industry), industry),",
            " scale = COALESCE(VALUES(scale), scale),",
            " address = COALESCE(VALUES(address), address),",
            " intro = COALESCE(VALUES(intro), intro),",
            " updated_at = NOW()",
            "</script>"})
    int batchUpsert(@Param("list") List<Company> list);

    @Select({"<script>",
            "SELECT id, company_name AS companyName FROM company WHERE company_name IN",
            "<foreach collection='names' item='name' open='(' separator=',' close=')'>#{name}</foreach>",
            "</script>"})
    List<Company> selectByNameIn(@Param("names") List<String> names);
}
