package com.rikkeipay.cost.model;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rikkeipay.cost.calculator.LlmCostCalculator;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public record TraceMetadata(
        String department,
        String environment,
        String userId,
        String sessionId,
        String model,
        BigDecimal estimatedCost
) {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("department", department);
        map.put("environment", environment);
        map.put("userId", userId);
        map.put("sessionId", sessionId);
        map.put("model", model);
        map.put("estimatedCost", estimatedCost != null ? estimatedCost.toPlainString() : "0.00000000");
        map.put("formattedCost", LlmCostCalculator.formatCost(estimatedCost));
        return map;
    }

    public String toJson() {
        try {
            return OBJECT_MAPPER.writeValueAsString(toMap());
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error converting TraceMetadata to JSON", e);
        }
    }
}
