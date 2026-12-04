package edu.niit.rcyc.curriculum;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@MapperScan("edu.niit.rcyc.curriculum.mapper")
@EnableFeignClients
public class CurriculumServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CurriculumServiceApplication.class, args);
    }
}
