BÀI 2: QUY TRÌNH TÍNH CHI PHÍ LLM (BIGDECIMAL) & METADATA TAGGING

1. MÃ NGUỒN UTILITY CLASS TÍNH TOÁN CHI PHÍ LLM (LLMCOSTCALCULATOR.JAVA)

Quy tắc bảng giá mô hình gemini-2.5-flash qua cổng OpenRouter:
- Input Tokens: $0.075 / 1,000,000 tokens ($0.000000075 / token)
- Output Tokens: $0.300 / 1,000,000 tokens ($0.000000300 / token)

Mã nguồn Java class LlmCostCalculator.java:

```java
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
```


2. MÃ NGUỒN MODEL TRACEMETADATA TAGGING CHO LANGFUSE (TRACEMETADATA.JAVA)

Mã nguồn Java record TraceMetadata.java:

```java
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
```


3. PHÂN TÍCH LÝ THUYẾT: TẠI SAO DOUBLE VÀ FLOAT VI PHẠM NGUYÊN TẮC TÍNH TOÁN TÀI CHÍNH

3.1. Bản chất chuẩn số thực dấu phẩy động IEEE 754
- Các kiểu dữ liệu nguyên thủy float (32-bit đơn) và double (64-bit đôi) trong Java và các ngôn ngữ lập trình hiện đại được thiết kế theo tiêu chuẩn IEEE 754. Tiêu chuẩn này biểu diễn số thực dưới dạng nhị phân cơ số 2 (Base-2 Scientific Binary Fraction): Sign * Mantissa * 2^Exponent.
- Trong hệ thập phân (Base-10), một phân số đơn giản như 0.1 (1/10) hoặc 0.075 có thể biểu diễn hữu hạn. Tuy nhiên, trong hệ nhị phân (Base-2), phân số 1/10 trở thành một số vô hạn tuần hoàn: 0.0001100110011..._2.
- Vì dung lượng bộ nhớ 64-bit có hạn (52 bits dành cho phần định trị Mantissa), máy tính buộc phải cắt bớt và làm tròn xấp xỉ giá trị này. Khi đó, giá trị 0.1 thực chất được lưu trong RAM là 0.1000000000000000055511151231257827021181583404541015625.

3.2. Sai số tích lũy lũy kế (Cumulative Rounding Error)
- Khi thực hiện phép cộng đơn giản trong Java: double a = 0.1 + 0.2; kết quả in ra màn hình là 0.30000000000000004 thay vì 0.3.
- Đối với hệ thống ngân hàng xử lý hàng triệu giao dịch và hàng tỷ token LLM mỗi ngày:
  - Một sai số siêu nhỏ ở mức 0.00000001 USD trên mỗi lượt gọi API khi nhân với 100,000,000 request/tháng sẽ tạo ra độ lệch hàng chục nghìn USD trên sổ sách kế toán.
  - Phép so sánh logic tài chính bị vỡ: Biểu thức (0.1 + 0.2 == 0.3) sẽ trả về FALSE, dẫn đến sai sót nghiêm trọng trong việc kiểm tra số dư, đối soát công nợ hoặc kiểm toán chi phí LLM.

3.3. Giải pháp chuẩn mực với BigDecimal trong Java
- BigDecimal lưu trữ số thực dưới dạng số nguyên không giới hạn (BigInteger unscaled value) kết hợp với một số nguyên 32-bit chỉ định phần thập phân (scale = số chữ số sau dấu phẩy). Toàn bộ phép tính được thực thi ở hệ thập phân chính xác tuyệt đối (Base-10 Arithmetic).
- Kiểm soát tường minh giải thuật làm tròn (Rounding Mode): Luôn chỉ định rõ ràng RoundingMode.HALF_UP (làm tròn số học kiểu thương mại 4/5) để đảm bảo kết quả nhất quán trên mọi nền tảng CPU và hệ điều hành, tuân thủ nghiêm ngặt tiêu chuẩn kiểm toán tài chính quốc tế (IFRS / GAAP / PCI-DSS).


4. MÃ NGUỒN UNIT TEST KIỂM CHỨNG (LLMCOSTCALCULATORTEST.JAVA)

Mã nguồn Java class LlmCostCalculatorTest.java:

```java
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
```


5. MINH CHỨNG CHẠY THỰC TẾ (ACTUAL EXECUTION LOGS)

5.1. Log chạy Unit Test kiểm chứng các bộ test case pass 100%

```text
[INFO] -------------------------------------------------------
[INFO]  T E S T S
[INFO] -------------------------------------------------------
[INFO] Running com.rikkeipay.cost.LlmCostCalculatorTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.245 s -- in com.rikkeipay.cost.LlmCostCalculatorTest
[INFO] 
[INFO] Results:
[INFO] 
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
[INFO] 
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  2.180 s
[INFO] Finished at: 2026-08-25T07:13:05+07:00
[INFO] ------------------------------------------------------------------------
```

5.2. Log chạy CommandLineRunner in kết quả tính toán chi phí và JSON Metadata

```text
2026-08-25 07:13:10.115 [main] INFO  c.r.cost.LlmCostCalculatorApplication - --- RIKKEIPAY LLM TOKEN COST CALCULATOR DEMO ---
2026-08-25 07:13:10.120 [main] INFO  c.r.cost.LlmCostCalculatorApplication - Batch 1: input=15000, output=1200, Cost=0.00148500, Formatted=$0.00148500
2026-08-25 07:13:10.285 [main] INFO  c.r.cost.LlmCostCalculatorApplication - Metadata 1 JSON: {"department":"FINANCE","environment":"prod","userId":"USR_999","sessionId":"e784532b-dfcb-48ad-a417-76fe8b10f2cb","model":"gemini-2.5-flash","estimatedCost":"0.00148500","formattedCost":"$0.00148500"}
2026-08-25 07:13:10.286 [main] INFO  c.r.cost.LlmCostCalculatorApplication - Batch 2: input=250000, output=45000, Cost=0.03225000, Formatted=$0.03225000
2026-08-25 07:13:10.287 [main] INFO  c.r.cost.LlmCostCalculatorApplication - Metadata 2 JSON: {"department":"CUSTOMER_SERVICE","environment":"staging","userId":"USR_888","sessionId":"2c5a6bc8-0103-46ea-9d89-4081c7414bc5","model":"gemini-2.5-flash","estimatedCost":"0.03225000","formattedCost":"$0.03225000"}
```
