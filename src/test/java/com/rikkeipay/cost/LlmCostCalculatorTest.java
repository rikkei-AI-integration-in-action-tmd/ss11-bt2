package com.rikkeipay.cost;

import com.rikkeipay.cost.calculator.LlmCostCalculator;
import com.rikkeipay.cost.model.TraceMetadata;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class LlmCostCalculatorTest {

    @Test
    @DisplayName("Test case 1: input=15000, output=1200 on gemini-2.5-flash")
    void testCalculateCostCase1() {
        long inputTokens = 15000;
        long outputTokens = 1200;
        String model = "gemini-2.5-flash";

        BigDecimal cost = LlmCostCalculator.calculateCost(inputTokens, outputTokens, model);
        String formatted = LlmCostCalculator.formatCost(cost);

        BigDecimal expectedCost = new BigDecimal("0.00148500");
        assertEquals(0, expectedCost.compareTo(cost), "Cost must match 0.00148500");
        assertEquals("$0.00148500", formatted, "Formatted string must match $0.00148500");
    }

    @Test
    @DisplayName("Test case 2: input=250000, output=45000 on gemini-2.5-flash")
    void testCalculateCostCase2() {
        long inputTokens = 250000;
        long outputTokens = 45000;
        String model = "gemini-2.5-flash";

        BigDecimal cost = LlmCostCalculator.calculateCost(inputTokens, outputTokens, model);
        String formatted = LlmCostCalculator.formatCost(cost);

        BigDecimal expectedCost = new BigDecimal("0.03225000");
        assertEquals(0, expectedCost.compareTo(cost), "Cost must match 0.03225000");
        assertEquals("$0.03225000", formatted, "Formatted string must match $0.03225000");
    }

    @Test
    @DisplayName("Test case 3: Local Ollama model should result in zero cost")
    void testLocalModelZeroCost() {
        long inputTokens = 50000;
        long outputTokens = 10000;
        String model = "qwen2.5-coder:7b";

        BigDecimal cost = LlmCostCalculator.calculateCost(inputTokens, outputTokens, model);
        String formatted = LlmCostCalculator.formatCost(cost);

        assertEquals(0, BigDecimal.ZERO.compareTo(cost));
        assertEquals("$0.00000000", formatted);
    }

    @Test
    @DisplayName("Test case 4: Zero tokens input and output")
    void testZeroTokens() {
        BigDecimal cost = LlmCostCalculator.calculateCost(0, 0, "gemini-2.5-flash");
        String formatted = LlmCostCalculator.formatCost(cost);

        assertEquals(0, BigDecimal.ZERO.compareTo(cost));
        assertEquals("$0.00000000", formatted);
    }

    @Test
    @DisplayName("Test case 5: TraceMetadata conversion to Map and JSON String")
    void testTraceMetadataConversion() {
        BigDecimal cost = new BigDecimal("0.00148500");
        TraceMetadata metadata = new TraceMetadata(
                "FINANCE",
                "prod",
                "USR_999",
                "SESSION_ABC_123",
                "gemini-2.5-flash",
                cost
        );

        Map<String, Object> map = metadata.toMap();
        assertEquals("FINANCE", map.get("department"));
        assertEquals("prod", map.get("environment"));
        assertEquals("USR_999", map.get("userId"));
        assertEquals("SESSION_ABC_123", map.get("sessionId"));
        assertEquals("gemini-2.5-flash", map.get("model"));
        assertEquals("0.00148500", map.get("estimatedCost"));
        assertEquals("$0.00148500", map.get("formattedCost"));

        String json = metadata.toJson();
        assertNotNull(json);
        assertTrue(json.contains("\"department\":\"FINANCE\""));
        assertTrue(json.contains("\"formattedCost\":\"$0.00148500\""));
    }

    @Test
    @DisplayName("Test case 6: Negative tokens should throw IllegalArgumentException")
    void testNegativeTokensValidation() {
        assertThrows(IllegalArgumentException.class, () ->
                LlmCostCalculator.calculateCost(-10, 100, "gemini-2.5-flash")
        );
    }
}
