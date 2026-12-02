package chat.liuxin.missionbook;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * 启动 MissionBook 后端，装配同一根包下已依赖的业务模块。
 */
@SpringBootApplication
public class MissionBookApplication {

    public static void main(String[] args) {
        SpringApplication.run(MissionBookApplication.class, args);


    }
}
