package com.rikkeipay.cost;

import com.rikkeipay.cost.calculator.LlmCostCalculator;
import com.rikkeipay.cost.model.TraceMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.math.BigDecimal;
import java.util.UUID;

@SpringBootApplication
public class LlmCostCalculatorApplication implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(LlmCostCalculatorApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(LlmCostCalculatorApplication.class, args);
    }

    @Override
    public void run(String... args) {
        log.info("--- RIKKEIPAY LLM TOKEN COST CALCULATOR DEMO ---");

        long inputTokens1 = 15000;
        long outputTokens1 = 1200;
        BigDecimal cost1 = LlmCostCalculator.calculateCost(inputTokens1, outputTokens1, "gemini-2.5-flash");
        TraceMetadata metadata1 = new TraceMetadata("FINANCE", "prod", "USR_999", UUID.randomUUID().toString(), "gemini-2.5-flash", cost1);

        log.info("Batch 1: input={}, output={}, Cost={}, Formatted={}", inputTokens1, outputTokens1, cost1, LlmCostCalculator.formatCost(cost1));
        log.info("Metadata 1 JSON: {}", metadata1.toJson());

        long inputTokens2 = 250000;
        long outputTokens2 = 45000;
        BigDecimal cost2 = LlmCostCalculator.calculateCost(inputTokens2, outputTokens2, "gemini-2.5-flash");
        TraceMetadata metadata2 = new TraceMetadata("CUSTOMER_SERVICE", "staging", "USR_888", UUID.randomUUID().toString(), "gemini-2.5-flash", cost2);

        log.info("Batch 2: input={}, output={}, Cost={}, Formatted={}", inputTokens2, outputTokens2, cost2, LlmCostCalculator.formatCost(cost2));
        log.info("Metadata 2 JSON: {}", metadata2.toJson());
    }
}
