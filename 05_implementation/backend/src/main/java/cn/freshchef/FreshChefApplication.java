package cn.freshchef;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 鲜厨管家后端入口（模块化单体）。
 *
 * <p>包结构：{@code cn.freshchef.<模块>.{api,application,domain,infrastructure}}，模块间只允许经对方
 * {@code api} 包依赖，且方向受 U24 约束（见 {@code ArchitectureTest}）。
 */
@SpringBootApplication
@EnableScheduling
@MapperScan(basePackages = "cn.freshchef", annotationClass = Mapper.class)
public class FreshChefApplication {

    public static void main(String[] args) {
        SpringApplication.run(FreshChefApplication.class, args);
    }
}
