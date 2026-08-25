package com.rikkeipay.cost.calculator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class LlmCostCalculator {

    private static final BigDecimal ONE_MILLION = new BigDecimal("1000000");
    public static final int CALCULATION_SCALE = 10;
    public static final int DISPLAY_SCALE = 8;

    private static final BigDecimal GEMINI_FLASH_INPUT_PRICE = new BigDecimal("0.075");
    private static final BigDecimal GEMINI_FLASH_OUTPUT_PRICE = new BigDecimal("0.300");

    private static final BigDecimal GPT4O_INPUT_PRICE = new BigDecimal("2.500");
    private static final BigDecimal GPT4O_OUTPUT_PRICE = new BigDecimal("10.000");

    private LlmCostCalculator() {
    }

    public static BigDecimal calculateCost(long inputTokens, long outputTokens, String model) {
        if (inputTokens < 0 || outputTokens < 0) {
            throw new IllegalArgumentException("Token counts cannot be negative");
        }

        BigDecimal inputPricePerMillion;
        BigDecimal outputPricePerMillion;

        String normalizedModel = model == null ? "gemini-2.5-flash" : model.toLowerCase().trim();

        if (normalizedModel.contains("gemini") || normalizedModel.contains("flash")) {
            inputPricePerMillion = GEMINI_FLASH_INPUT_PRICE;
            outputPricePerMillion = GEMINI_FLASH_OUTPUT_PRICE;
        } else if (normalizedModel.contains("gpt-4o")) {
            inputPricePerMillion = GPT4O_INPUT_PRICE;
            outputPricePerMillion = GPT4O_OUTPUT_PRICE;
        } else if (normalizedModel.contains("qwen") || normalizedModel.contains("llama") || normalizedModel.contains("local") || normalizedModel.contains("ollama")) {
            inputPricePerMillion = BigDecimal.ZERO;
            outputPricePerMillion = BigDecimal.ZERO;
        } else {
            inputPricePerMillion = GEMINI_FLASH_INPUT_PRICE;
            outputPricePerMillion = GEMINI_FLASH_OUTPUT_PRICE;
        }

        BigDecimal inputTokensBd = BigDecimal.valueOf(inputTokens);
        BigDecimal outputTokensBd = BigDecimal.valueOf(outputTokens);

        BigDecimal inputCost = inputTokensBd.multiply(inputPricePerMillion)
                .divide(ONE_MILLION, CALCULATION_SCALE, RoundingMode.HALF_UP);

        BigDecimal outputCost = outputTokensBd.multiply(outputPricePerMillion)
                .divide(ONE_MILLION, CALCULATION_SCALE, RoundingMode.HALF_UP);

        BigDecimal totalCost = inputCost.add(outputCost);

        return totalCost.setScale(DISPLAY_SCALE, RoundingMode.HALF_UP);
    }

    public static String formatCost(BigDecimal cost) {
        if (cost == null) {
            return "$0.00000000";
        }
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        DecimalFormat formatter = new DecimalFormat("$0.00000000", symbols);
        return formatter.format(cost.setScale(DISPLAY_SCALE, RoundingMode.HALF_UP));
    }
}
