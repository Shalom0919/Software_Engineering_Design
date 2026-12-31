package cn.freshchef.preentry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.FileStore;
import cn.freshchef.common.domain.Role;
import cn.freshchef.common.domain.Unit;
import cn.freshchef.integration.api.BillGateway;
import cn.freshchef.integration.api.BillPayload;
import cn.freshchef.integration.api.BillQuery;
import cn.freshchef.preentry.api.PreEntryService;
import cn.freshchef.support.WebTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;

/** API-PRE-01～09、双轨确认、条目修订与 J4 归档测试。 */
class PreEntryApiTest extends WebTestBase {

    @MockBean
    private BillGateway billGateway;

    @MockBean
    private FileStore fileStore;

    @Autowired
    private PreEntryService preEntryService;

    @Autowired
    private Clock clock;

    @Test
    void importBillFiltersRowsAndIsIdempotent() throws Exception {
        String username = uniqueName("preimp");
        String token = registerUser(username);
        BillPayload payload = billDetail("BILL-001", "25.50",
                item("番茄", "500", Unit.G, "15.00"),
                item("抽纸", "2", Unit.PACK, "10.00"),
                item("优惠", "1", Unit.PIECE, "-5.00"),
                item(" ", "1", Unit.PIECE, "3.00"));
        when(billGateway.fetchBill(any())).thenReturn(payload);

        JsonNode first = data(postJson("/api/v1/preentry/batches",
                Map.of("source", "PAY_BILL", "billRef", "BILL-001"), token));
        long batchId = first.get("batchId").asLong();
        assertThat(first.get("source").asText()).isEqualTo("PAY_BILL");
        assertThat(first.get("filteredCount").asInt()).isEqualTo(2);
        assertThat(first.get("totalWarning").asBoolean()).isFalse();
        assertThat(first.get("itemsAmount").asText()).isEqualTo("25.00");
        assertThat(first.get("items")).hasSize(2);
        assertThat(first.get("items").get(0).get("rawName").asText()).isEqualTo("番茄");
        assertThat(first.get("items").get(0).get("itemType").asText()).isEqualTo("FOOD");
        assertThat(first.get("items").get(0).get("category").asText()).isEqualTo("VEGETABLE");
        assertThat(first.get("items").get(0).get("storageZone").asText()).isEqualTo("FRIDGE");
        assertThat(first.get("items").get(0).get("processStatus").asText()).isEqualTo("PENDING");
        assertThat(first.get("items").get(0).get("dictMatched").asBoolean()).isTrue();
        assertThat(first.get("items").get(0).get("expireDate").isNull()).isFalse();
        assertThat(first.get("items").get(1).get("itemType").asText()).isEqualTo("NON_FOOD");
        assertThat(first.get("items").get(1).get("category").asText()).isEqualTo("HOUSEHOLD");
        assertThat(first.get("items").get(1).get("storageZone").isNull()).isTrue();

        JsonNode duplicate = data(postJson("/api/v1/preentry/batches",
                Map.of("source", "PAY_BILL", "billRef", "BILL-001"), token));
        assertThat(duplicate.get("batchId").asLong()).isEqualTo(batchId);

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM pre_entry_batch WHERE user_id = ?",
                Long.class, userIdOf(username))).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM pre_entry_item WHERE user_id = ?",
                Long.class, userIdOf(username))).isEqualTo(2);

        mvc.perform(get("/api/v1/preentry/batches/{batchId}", batchId)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.batchId").value(batchId))
                .andExpect(jsonPath("$.data.items.length()").value(2));
    }

    @Test
    void confirmStocksFoodAndRecordsNonFoodInOneTransaction() throws Exception {
        String username = uniqueName("preconf");
        String token = registerUser(username);
        long userId = userIdOf(username);
        when(billGateway.fetchBill(any())).thenReturn(billDetail("BILL-002", "25.00",
                item("番茄", "500", Unit.G, "15.00"),
                item("抽纸", "2", Unit.PACK, "10.00")));

        long batchId = data(postJson("/api/v1/preentry/batches",
                Map.of("source", "PAY_BILL", "billRef", "BILL-002"), token)).get("batchId").asLong();

        JsonNode confirmed = data(postJson("/api/v1/preentry/batches/" + batchId + "/confirm",
                Map.of(), token));
        assertThat(confirmed.get("foodCount").asInt()).isEqualTo(1);
        assertThat(confirmed.get("nonFoodCount").asInt()).isEqualTo(1);
        assertThat(confirmed.get("foodIds")).hasSize(1);
        assertThat(confirmed.get("expenseIds")).hasSize(2);
        String confirmedAt = confirmed.get("confirmedAt").asText();

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM food_item WHERE user_id = ? "
                + "AND pre_entry_item_id IS NOT NULL", Long.class, userId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM expense_record WHERE user_id = ?",
                Long.class, userId)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM pre_entry_item "
                        + "WHERE batch_id = ? AND process_status = 'CONFIRMED_FOOD'",
                Long.class, batchId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM pre_entry_item "
                + "WHERE batch_id = ? AND process_status = 'CONFIRMED_NON_FOOD'",
                Long.class, batchId)).isEqualTo(1);

        JsonNode retry = data(postJson("/api/v1/preentry/batches/" + batchId + "/confirm",
                Map.of(), token));
        assertThat(retry.get("confirmedAt").asText().substring(0, 19)).isEqualTo(confirmedAt.substring(0, 19));
        assertThat(retry.get("foodCount").asInt()).isEqualTo(1);
        assertThat(retry.get("nonFoodCount").asInt()).isEqualTo(1);
        assertThat(retry.get("foodIds")).isEqualTo(confirmed.get("foodIds"));
        assertThat(retry.get("expenseIds")).isEqualTo(confirmed.get("expenseIds"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM expense_record WHERE user_id = ?",
                Long.class, userId)).isEqualTo(2);

        mvc.perform(get("/api/v1/preentry/batches")
                        .param("confirmed", "true")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].batchId").value(batchId));

        mvc.perform(get("/api/v1/preentry/batches")
                        .param("confirmed", "false")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));

        mvc.perform(get("/api/v1/preentry/non-food-items")
                        .param("month", LocalDate.now().toString().substring(0, 7))
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].rawName").value("抽纸"));
    }

    @Test
    void importedPurchaseDateDrivesExpiryBothLedgersAndMonthlyDetails() throws Exception {
        String username = uniqueName("prelate");
        String token = registerUser(username);
        long userId = userIdOf(username);
        LocalDate purchased = LocalDate.now(clock).withDayOfMonth(1).minusDays(1);
        BillPayload bill = billDetail("LATE", "25.00",
                item("番茄", "500", Unit.G, "15.00"), item("抽纸", "2", Unit.PACK, "10.00"));
        bill.setPurchaseDate(purchased);
        when(billGateway.fetchBill(any())).thenReturn(bill);

        JsonNode batch = data(postJson("/api/v1/preentry/batches",
                Map.of("source", "PAY_BILL", "billRef", "LATE"), token).andExpect(status().isOk()));
        String url = "/api/v1/preentry/batches/" + batch.get("batchId").asLong();
        JsonNode first = data(postJson(url + "/confirm", Map.of(), token).andExpect(status().isOk()));
        assertThat(data(postJson(url + "/confirm", Map.of(), token))).isEqualTo(first);
        assertThat(jdbc.queryForObject("SELECT purchase_date FROM food_item WHERE user_id = ?",
                LocalDate.class, userId)).isEqualTo(purchased);
        assertThat(jdbc.queryForObject("SELECT expire_date FROM food_item WHERE user_id = ?",
                LocalDate.class, userId)).isEqualTo(purchased.plusDays(7));
        mvc.perform(get("/api/v1/ledger/daily").param("month", YearMonth.from(purchased).toString())
                        .header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.data.monthFoodAmount").value("15.00"))
                .andExpect(jsonPath("$.data.monthNonFoodAmount").value("10.00"))
                .andExpect(jsonPath("$.data.days[0].date").value(purchased.toString()));
        mvc.perform(get(url).header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.data.purchaseDate").value(purchased.toString()));
        mvc.perform(get("/api/v1/preentry/non-food-items").param("month", YearMonth.from(purchased).toString())
                        .header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.data.list[0].rawName").value("抽纸"));
        mvc.perform(get("/api/v1/preentry/non-food-items").param("month", YearMonth.now(clock).toString())
                        .header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.data.total").value(0));
    }

    @Test
    void undatedOrderNeedsOnePurchaseDateBeforeConfirmation() throws Exception {
        String token = registerUser(uniqueName("nodate"));
        LocalDate today = LocalDate.now(clock);
        BillPayload bill = billDetail("NO-DATE", "15.00",
                item("牛奶", "1000", Unit.ML, "12.00"), item("抽纸", "1", Unit.PACK, "3.00"));
        bill.setPurchaseDate(null);
        when(billGateway.fetchBill(any())).thenReturn(bill);
        JsonNode batch = data(postJson("/api/v1/preentry/batches",
                Map.of("source", "GROCERY_ORDER", "billRef", "NO-DATE"), token));
        String url = "/api/v1/preentry/batches/" + batch.get("batchId").asLong();
        String edit = url + "/items/" + batch.get("items").get(0).get("preId").asLong();
        postJson(url + "/confirm", Map.of(), token).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        mvc.perform(put(edit).header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("purchaseDate", today.plusDays(1)))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(10001));
        mvc.perform(put(edit).header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("purchaseDate", today.minusDays(3), "reviewed", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.purchaseDate").value(today.minusDays(3).toString()))
                .andExpect(jsonPath("$.data.items[0].expireDate").value(today.plusDays(4).toString()));
        mvc.perform(put(edit).header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("purchaseDate", today))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(10001));
        postJson(url + "/confirm", Map.of(), token).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.expenseIds.length()").value(2));
    }

    @Test
    void completingDateOnNonFoodPreservesManualExpiryAndOtherReviewFlags() throws Exception {
        String token = registerUser(uniqueName("predate"));
        LocalDate today = LocalDate.now(clock);
        BillPayload bill = billDetail("MIXED", "21.00", item("牛奶", "1", Unit.L, "12.00"),
                item("番茄", "200", Unit.G, "6.00"), item("抽纸", "1", Unit.PACK, "3.00"));
        bill.setPurchaseDate(today.plusDays(1));
        when(billGateway.fetchBill(any())).thenReturn(bill);
        Map<String, String> request = Map.of("source", "PAY_BILL", "billRef", "MIXED");
        postJson("/api/v1/preentry/batches", request, token).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        bill.setPurchaseDate(null);
        JsonNode batch = data(postJson("/api/v1/preentry/batches", request, token).andExpect(status().isOk()));
        String url = "/api/v1/preentry/batches/" + batch.get("batchId").asLong();
        JsonNode items = batch.get("items");
        mvc.perform(put(url + "/items/" + items.get(0).get("preId").asLong())
                        .header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("expireDate", today.plusDays(1), "reviewed", true))))
                .andExpect(status().isOk());
        mvc.perform(put(url + "/items/" + items.get(2).get("preId").asLong())
                        .header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("purchaseDate", today.minusDays(3)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].expireDate").value(today.plusDays(1).toString()))
                .andExpect(jsonPath("$.data.items[1].expireDate").value(today.plusDays(4).toString()))
                .andExpect(jsonPath("$.data.items[1].processStatus").value("REVIEW"))
                .andExpect(jsonPath("$.data.items[2].expireDate").doesNotExist());
        postJson(url + "/confirm", Map.of(), token).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(31001));
    }

    @Test
    void reviewItemBlocksConfirmUntilRevised() throws Exception {
        String token = registerUser(uniqueName("prerev"));
        when(billGateway.fetchBill(any())).thenReturn(billDetail("BILL-003", "5.00",
                item("神秘食材", "100", Unit.G, "5.00")));

        JsonNode batch = data(postJson("/api/v1/preentry/batches",
                Map.of("source", "PAY_BILL", "billRef", "BILL-003"), token));
        long batchId = batch.get("batchId").asLong();
        long preId = batch.get("items").get(0).get("preId").asLong();
        assertThat(batch.get("items").get(0).get("processStatus").asText()).isEqualTo("REVIEW");

        postJson("/api/v1/preentry/batches/" + batchId + "/confirm", Map.of(), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(31001));

        mvc.perform(put("/api/v1/preentry/batches/{batchId}/items/{preId}", batchId, preId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", bearer(token))
                        .content(json.writeValueAsString(Map.of(
                                "rawName", "神秘蔬菜",
                                "itemType", "FOOD",
                                "category", "VEGETABLE",
                                "quantity", "100",
                                "unit", "g",
                                "price", "5.00",
                                "storageZone", "FRIDGE",
                                "expireDate", LocalDate.now().plusDays(3).toString(),
                                "reviewed", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].processStatus").value("PENDING"));

        postJson("/api/v1/preentry/batches/" + batchId + "/confirm", Map.of(), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.foodCount").value(1));
    }

    @Test
    void totalWarningRequiresTotalReviewedFlag() throws Exception {
        String token = registerUser(uniqueName("prewarn"));
        when(billGateway.fetchBill(any())).thenReturn(billDetail("BILL-004", "100.00",
                item("番茄", "100", Unit.G, "10.00")));

        JsonNode batch = data(postJson("/api/v1/preentry/batches",
                Map.of("source", "PAY_BILL", "billRef", "BILL-004"), token));
        long batchId = batch.get("batchId").asLong();
        assertThat(batch.get("totalWarning").asBoolean()).isTrue();

        postJson("/api/v1/preentry/batches/" + batchId + "/confirm", Map.of(), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(31001));

        postJson("/api/v1/preentry/batches/" + batchId + "/confirm",
                Map.of("totalReviewed", true), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.foodCount").value(1));
    }

    @Test
    void reviseAndDeleteRecomputeTotalsAndConfirmedBatchIsLocked() throws Exception {
        String token = registerUser(uniqueName("preedit"));
        when(billGateway.fetchBill(any())).thenReturn(billDetail("BILL-005", "12.00",
                item("番茄", "100", Unit.G, "10.00"),
                item("鸡蛋", "2", Unit.PIECE, "5.00")));

        JsonNode batch = data(postJson("/api/v1/preentry/batches",
                Map.of("source", "PAY_BILL", "billRef", "BILL-005"), token));
        long batchId = batch.get("batchId").asLong();
        long tomatoId = batch.get("items").get(0).get("preId").asLong();
        long eggId = batch.get("items").get(1).get("preId").asLong();
        assertThat(batch.get("totalWarning").asBoolean()).isTrue();

        mvc.perform(put("/api/v1/preentry/batches/{batchId}/items/{preId}", batchId, tomatoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", bearer(token))
                        .content(json.writeValueAsString(Map.of("price", "12.00"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.itemsAmount").value("17.00"))
                .andExpect(jsonPath("$.data.totalWarning").value(true));

        mvc.perform(delete("/api/v1/preentry/batches/{batchId}/items/{preId}", batchId, eggId)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.itemsAmount").value("12.00"))
                .andExpect(jsonPath("$.data.totalWarning").value(false));

        postJson("/api/v1/preentry/batches/" + batchId + "/confirm", Map.of(), token)
                .andExpect(status().isOk());

        mvc.perform(put("/api/v1/preentry/batches/{batchId}/items/{preId}", batchId, tomatoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", bearer(token))
                        .content(json.writeValueAsString(Map.of("price", "8.00"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(31004));
        mvc.perform(delete("/api/v1/preentry/batches/{batchId}/items/{preId}", batchId, tomatoId)
                        .header("Authorization", bearer(token)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(31004));

        String otherToken = registerUser(uniqueName("preother"));
        mvc.perform(get("/api/v1/preentry/batches/{batchId}", batchId)
                        .header("Authorization", bearer(otherToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10002));
    }

    @Test
    void billsListMarksImported() throws Exception {
        String token = registerUser(uniqueName("prebills"));
        BillPayload list = new BillPayload();
        list.setBills(List.of(billSummary("BILL-A", "12.00"), billSummary("BILL-B", "8.00")));
        BillPayload detail = billDetail("BILL-A", "12.00", item("番茄", "100", Unit.G, "12.00"));
        when(billGateway.fetchBill(any())).thenAnswer(invocation -> {
            BillQuery query = invocation.getArgument(0);
            return query.getBillRef() == null ? list : detail;
        });

        mvc.perform(get("/api/v1/preentry/bills")
                        .param("source", "PAY_BILL")
                        .param("days", "7")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].imported").value(false));

        postJson("/api/v1/preentry/batches",
                Map.of("source", "PAY_BILL", "billRef", "BILL-A"), token)
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/preentry/bills")
                        .param("source", "PAY_BILL")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].billRef").value("BILL-A"))
                .andExpect(jsonPath("$.data[0].imported").value(true))
                .andExpect(jsonPath("$.data[1].imported").value(false));
    }

    @Test
    void barcodeImportAndExternalErrors() throws Exception {
        String token = registerUser(uniqueName("prebar"));
        BillPayload barcode = new BillPayload();
        barcode.setName("牛奶");
        barcode.setNetContent(new BigDecimal("1000"));
        barcode.setUnit(Unit.ML);
        barcode.setRefPrice(new BigDecimal("12.50"));
        barcode.setShelfLifeDays(7);
        when(billGateway.fetchBill(any())).thenReturn(barcode);

        postJson("/api/v1/preentry/batches",
                Map.of("source", "BARCODE", "barcode", "6901234567890"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.source").value("BARCODE"))
                .andExpect(jsonPath("$.data.purchaseDate").value(LocalDate.now(clock).toString()))
                .andExpect(jsonPath("$.data.items[0].rawName").value("牛奶"))
                .andExpect(jsonPath("$.data.items[0].itemType").value("FOOD"))
                .andExpect(jsonPath("$.data.items[0].category").value("EGG_DAIRY"))
                .andExpect(jsonPath("$.data.items[0].unit").value("ml"))
                .andExpect(jsonPath("$.data.items[0].processStatus").value("PENDING"));

        doThrow(new BizException(ErrorCode.BARCODE_NOT_FOUND)).when(billGateway).fetchBill(any());
        postJson("/api/v1/preentry/batches",
                Map.of("source", "BARCODE", "barcode", "6900000000000"), token)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(31005));

        doThrow(new BizException(ErrorCode.BILL_SERVICE_UNAVAILABLE)).when(billGateway).fetchBill(any());
        postJson("/api/v1/preentry/batches",
                Map.of("source", "PAY_BILL", "billRef", "BILL-DOWN"), token)
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value(91001));
    }

    @Test
    void validatesParametersAndAuth() throws Exception {
        String token = registerUser(uniqueName("preval"));

        postJson("/api/v1/preentry/batches", Map.of("source", "PAY_BILL"), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        postJson("/api/v1/preentry/batches", Map.of("source", "BARCODE", "barcode", "123"), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        postJson("/api/v1/preentry/batches", Map.of(), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));

        postJson("/api/v1/preentry/batches",
                Map.of("source", "PAY_BILL", "billRef", "BILL-X"), null)
                .andExpect(status().isUnauthorized());
        postJson("/api/v1/preentry/batches",
                Map.of("source", "PAY_BILL", "billRef", "BILL-X"), adminToken(Role.SYSTEM_ADMIN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(22001));

        mvc.perform(get("/api/v1/preentry/batches")
                        .param("page", "0")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        mvc.perform(get("/api/v1/preentry/non-food-items")
                        .param("month", "2026/12")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10001));
        mvc.perform(get("/api/v1/preentry/non-food-items")
                        .param("month", "2026-12"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void archiveCleansReceiptImageAndLogicallyDeletesOldConfirmedBatch() throws Exception {
        String username = uniqueName("prearch");
        String token = registerUser(username);
        when(billGateway.fetchBill(any())).thenReturn(billDetail("BILL-ARCH", "5.00",
                item("番茄", "100", Unit.G, "5.00")));
        long batchId = data(postJson("/api/v1/preentry/batches",
                Map.of("source", "PAY_BILL", "billRef", "BILL-ARCH"), token)).get("batchId").asLong();
        postJson("/api/v1/preentry/batches/" + batchId + "/confirm", Map.of(), token)
                .andExpect(status().isOk());

        LocalDateTime old = LocalDateTime.now().minusDays(200);
        jdbc.update("UPDATE pre_entry_batch SET created_at = ?, confirmed_at = ?, "
                + "receipt_object_key = 'receipt/old.jpg' WHERE id = ?", old, old, batchId);
        jdbc.update("UPDATE pre_entry_item SET created_at = ? WHERE batch_id = ?", old, batchId);

        preEntryService.archive(LocalDate.now());

        verify(fileStore).delete("receipt/old.jpg");
        assertThat(jdbc.queryForObject("SELECT deleted FROM pre_entry_batch WHERE id = ?",
                Boolean.class, batchId)).isTrue();
        assertThat(jdbc.queryForObject("SELECT deleted FROM pre_entry_item WHERE batch_id = ?",
                Boolean.class, batchId)).isTrue();
    }

    @Test
    void confirmationRetryExcludesExpensesAddedLater() throws Exception {
        String user = uniqueName("revzero");
        String token = registerUser(user);
        when(billGateway.fetchBill(any())).thenReturn(billDetail("BILL-ZERO", "0.00",
                item("番茄", "500", Unit.G, "0.00"), item("抽纸", "1", Unit.PACK, "0.00")));
        long batch = data(postJson("/api/v1/preentry/batches",
                Map.of("source", "PAY_BILL", "billRef", "BILL-ZERO"), token)).get("batchId").asLong();
        String url = "/api/v1/preentry/batches/" + batch + "/confirm";
        JsonNode first = data(postJson(url, Map.of(), token).andExpect(status().isOk()));
        assertThat(first.get("expenseIds")).isEmpty();
        assertThat(first.get("foodIds")).hasSize(1);
        assertThat(first.get("nonFoodCount").asInt()).isOne();

        long foodId = first.get("foodIds").get(0).asLong();
        mvc.perform(put("/api/v1/inventory/foods/" + foodId)
                        .contentType(MediaType.APPLICATION_JSON).header("Authorization", bearer(token))
                        .content(json.writeValueAsString(Map.of("price", "8.00"))))
                .andExpect(status().isOk());
        JsonNode retry = data(postJson(url, Map.of(), token).andExpect(status().isOk()));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM expense_record WHERE user_id = ?",
                Long.class, userIdOf(user))).isOne();
        assertThat(retry).isEqualTo(first);
        postJson("/api/v1/preentry/batches", Map.of("source", "PAY_BILL", "billRef", "BILL-ZERO"), token)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.batchId").value(batch));
    }

    @Test
    void preEntryEditsAcceptLimitAndRejectExcess() throws Exception {
        String token = registerUser(uniqueName("revprice"));
        when(billGateway.fetchBill(any())).thenReturn(billDetail("BILL-PRICE", "10.00",
                item("番茄", "100", Unit.G, "10.00")));
        JsonNode batch = data(postJson("/api/v1/preentry/batches",
                Map.of("source", "PAY_BILL", "billRef", "BILL-PRICE"), token));
        String batchUrl = "/api/v1/preentry/batches/" + batch.get("batchId").asLong();
        String route = batchUrl + "/items/" + batch.get("items").get(0).get("preId").asLong();
        for (String field : List.of("price", "quantity")) {
            mvc.perform(put(route).contentType(MediaType.APPLICATION_JSON)
                            .header("Authorization", bearer(token))
                            .content(json.writeValueAsString(Map.of(field, "100000"))))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(10001));
        }
        mvc.perform(put(route).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", bearer(token))
                        .content(json.writeValueAsString(Map.of("price", "99999", "quantity", "99999"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.itemsAmount").value("99999.00"));
        postJson(batchUrl + "/confirm", Map.of("totalReviewed", true), token)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.foodCount").value(1));
    }

    @Test
    void confirmationRejectsImportedValuesAboveLimit() throws Exception {
        String token = registerUser(uniqueName("premax"));
        for (String field : List.of("price", "quantity")) {
            String amount = field.equals("price") ? "100000" : "10";
            String quantity = field.equals("quantity") ? "100000" : "100";
            when(billGateway.fetchBill(any())).thenReturn(billDetail(field, amount,
                    item("番茄", quantity, Unit.G, amount)));
            long id = data(postJson("/api/v1/preentry/batches",
                    Map.of("source", "PAY_BILL", "billRef", field), token)).get("batchId").asLong();
            postJson("/api/v1/preentry/batches/" + id + "/confirm", Map.of(), token)
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(10001));
        }
    }

    @Test
    void warningUsesExactDifferenceAndStrictThreshold() throws Exception {
        String token = registerUser(uniqueName("revsum"));
        for (String sum : List.of("1050.00", "950.00", "1050.04", "949.99")) {
            when(billGateway.fetchBill(any())).thenReturn(billDetail(sum, "1000.00",
                    item("番茄", "500", Unit.G, sum)));
            JsonNode batch = data(postJson("/api/v1/preentry/batches",
                    Map.of("source", "PAY_BILL", "billRef", sum), token));
            boolean exceeds = sum.equals("1050.04") || sum.equals("949.99");
            assertThat(batch.get("totalWarning").asBoolean()).as("明细合计 %s", sum).isEqualTo(exceeds);
        }
    }

    private BillPayload billDetail(String billRef, String total, BillPayload.Item... items) {
        BillPayload payload = new BillPayload();
        payload.setBillRef(billRef);
        payload.setChannel(cn.freshchef.common.domain.PreEntrySource.PAY_BILL);
        payload.setPurchaseDate(LocalDate.now(clock));
        payload.setTotalAmount(new BigDecimal(total));
        payload.setItemCount(items.length);
        payload.setItems(List.of(items));
        return payload;
    }

    private static BillPayload.Item item(String name, String quantity, Unit unit, String amount) {
        BillPayload.Item item = new BillPayload.Item();
        item.setRawName(name);
        item.setQuantity(new BigDecimal(quantity));
        item.setUnit(unit);
        item.setAmount(new BigDecimal(amount));
        return item;
    }

    private static BillPayload.Bill billSummary(String billRef, String total) {
        BillPayload.Bill bill = new BillPayload.Bill();
        bill.setBillRef(billRef);
        bill.setMerchant("模拟超市");
        bill.setPaidAt(LocalDateTime.now().minusDays(1));
        bill.setTotalAmount(new BigDecimal(total));
        bill.setItemCount(1);
        return bill;
    }

    private long userIdOf(String username) {
        return jdbc.queryForObject("SELECT user_id FROM user_account WHERE username = ?",
                Long.class, username);
    }
}
