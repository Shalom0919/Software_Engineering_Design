package cn.freshchef.integration.infrastructure;

import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.common.domain.PreEntrySource;
import cn.freshchef.common.domain.Unit;
import cn.freshchef.integration.api.BillGateway;
import cn.freshchef.integration.api.BillPayload;
import cn.freshchef.integration.api.BillQuery;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * 条码与账单网关实现（概要设计 5.2）：只取数，不写业务表。
 * 默认调用独立部署的 WireMock；换成真实上游时只改 base-url 与本类内部的路径映射。
 */
public class BillGatewayImpl implements BillGateway {

    private final RestClient client;

    public BillGatewayImpl(RestClient client) {
        this.client = client;
    }

    @Override
    public BillPayload fetchBill(BillQuery query) {
        if (query == null || query.getSource() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "查询来源不能为空");
        }
        try {
            return switch (query.getSource()) {
                case BARCODE -> fetchBarcode(query);
                case PAY_BILL, GROCERY_ORDER -> query.getBillRef() == null
                        ? fetchBillList(query) : fetchBillDetail(query);
                default -> throw new BizException(ErrorCode.PARAM_INVALID, "该来源不支持账单查询");
            };
        } catch (RestClientResponseException e) {
            if (query.getSource() == PreEntrySource.BARCODE && e.getStatusCode().value() == 404) {
                throw new BizException(ErrorCode.BARCODE_NOT_FOUND);
            }
            throw new BizException(ErrorCode.BILL_SERVICE_UNAVAILABLE);
        } catch (RestClientException e) {
            throw new BizException(ErrorCode.BILL_SERVICE_UNAVAILABLE);
        }
    }

    private BillPayload fetchBarcode(BillQuery query) {
        if (query.getBarcode() == null || query.getBarcode().isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "条码不能为空");
        }
        JsonNode root = client.get()
                .uri("/mock/v1/barcodes/{barcode}", query.getBarcode())
                .retrieve()
                .body(JsonNode.class);
        if (root == null) {
            throw new BizException(ErrorCode.BILL_SERVICE_UNAVAILABLE);
        }
        BillPayload payload = new BillPayload();
        payload.setName(text(root, "name"));
        payload.setBrand(text(root, "brand"));
        payload.setItemType(enumValue(ItemType.class, text(root, "itemType")));
        payload.setCategoryHint(enumValue(Category.class, text(root, "categoryHint")));
        payload.setUnit(unit(text(root, "unit")));
        payload.setNetContent(decimal(root, "netContent"));
        payload.setRefPrice(decimal(root, "refPrice"));
        payload.setShelfLifeDays(integer(root, "shelfLifeDays"));
        return payload;
    }

    private BillPayload fetchBillList(BillQuery query) {
        if (query.getPayerRef() == null || query.getPayerRef().isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "付款人标识不能为空");
        }
        int days = query.getDays() == null ? 7 : query.getDays();
        if (days < 1 || days > 30) {
            throw new BizException(ErrorCode.PARAM_INVALID, "回看天数须在 1～30 之间");
        }
        JsonNode root = client.get()
                .uri(builder -> builder.path("/mock/v1/bills")
                        .queryParam("channel", query.getSource().name())
                        .queryParam("payerRef", query.getPayerRef())
                        .queryParam("days", days)
                        .build())
                .retrieve()
                .body(JsonNode.class);
        if (root == null) {
            throw new BizException(ErrorCode.BILL_SERVICE_UNAVAILABLE);
        }
        BillPayload payload = new BillPayload();
        List<BillPayload.Bill> bills = new ArrayList<>();
        JsonNode nodes = root.get("bills");
        if (nodes != null && nodes.isArray()) {
            for (JsonNode node : nodes) {
                BillPayload.Bill bill = new BillPayload.Bill();
                bill.setBillRef(text(node, "billRef"));
                bill.setMerchant(text(node, "merchant"));
                bill.setPaidAt(dateTime(text(node, "paidAt")));
                bill.setTotalAmount(decimal(node, "totalAmount"));
                bill.setItemCount(integer(node, "itemCount"));
                bills.add(bill);
            }
        }
        payload.setBills(bills);
        return payload;
    }

    private BillPayload fetchBillDetail(BillQuery query) {
        JsonNode root = client.get()
                .uri("/mock/v1/bills/{billRef}", query.getBillRef())
                .retrieve()
                .body(JsonNode.class);
        if (root == null) {
            throw new BizException(ErrorCode.BILL_SERVICE_UNAVAILABLE);
        }
        BillPayload payload = new BillPayload();
        payload.setBillRef(text(root, "billRef"));
        payload.setChannel(enumValue(PreEntrySource.class, text(root, "channel")));
        payload.setMerchant(text(root, "merchant"));
        payload.setPaidAt(dateTime(text(root, "paidAt")));
        String purchaseDate = text(root, "purchaseDate");
        payload.setPurchaseDate(purchaseDate == null ? null : LocalDate.parse(purchaseDate));
        payload.setTotalAmount(decimal(root, "totalAmount"));

        List<BillPayload.Item> items = new ArrayList<>();
        JsonNode nodes = root.get("items");
        if (nodes != null && nodes.isArray()) {
            for (JsonNode node : nodes) {
                BillPayload.Item item = new BillPayload.Item();
                item.setRawName(text(node, "rawName"));
                item.setQuantity(decimal(node, "quantity"));
                item.setUnit(unit(text(node, "unit")));
                item.setAmount(decimal(node, "amount"));
                items.add(item);
            }
        }
        payload.setItems(items);
        payload.setItemCount(integer(root, "itemCount") == null ? items.size() : integer(root, "itemCount"));
        return payload;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private static BigDecimal decimal(JsonNode node, String field) {
        String value = text(node, field);
        return value == null || value.isBlank() ? null : new BigDecimal(value);
    }

    private static Integer integer(JsonNode node, String field) {
        String value = text(node, field);
        return value == null || value.isBlank() ? null : Integer.valueOf(value);
    }

    private static Unit unit(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        try {
            return Unit.fromCode(code);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static <E extends Enum<E>> E enumValue(Class<E> type, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static LocalDateTime dateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(value).toLocalDateTime();
        } catch (DateTimeParseException e) {
            try {
                return LocalDateTime.parse(value);
            } catch (DateTimeParseException ignored) {
                return null;
            }
        }
    }
}
