package com.instatool;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class InstaToolApplication {
    public static void main(String[] args) {
        SpringApplication.run(InstaToolApplication.class, args);
        System.out.println("=================================");
        System.out.println("  인스타 판매 보조툴 실행 완료!");
        System.out.println("  http://localhost:8081 으로 접속하세요");
        System.out.println("=================================");
    }
}
