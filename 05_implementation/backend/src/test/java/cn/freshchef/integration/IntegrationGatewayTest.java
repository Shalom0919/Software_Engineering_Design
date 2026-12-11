package cn.freshchef.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.ObjectKey;
import cn.freshchef.common.api.UploadSource;
import cn.freshchef.common.domain.Category;
import cn.freshchef.common.domain.ItemType;
import cn.freshchef.common.domain.PreEntrySource;
import cn.freshchef.common.domain.PushResult;
import cn.freshchef.common.domain.Unit;
import cn.freshchef.integration.api.BillPayload;
import cn.freshchef.integration.api.BillQuery;
import cn.freshchef.integration.api.LlmRequest;
import cn.freshchef.integration.api.LlmResult;
import cn.freshchef.integration.infrastructure.BillGatewayImpl;
import cn.freshchef.integration.infrastructure.CosFileStore;
import cn.freshchef.integration.infrastructure.LlmGatewayImpl;
import cn.freshchef.integration.infrastructure.WechatGatewayImpl;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** 外部网关的解析与失败映射测试：用 MockRestServiceServer 代替 WireMock。 */
class IntegrationGatewayTest {

    private static final String BASE = "http://mock";

    @Test
    void billGatewayParsesBarcodeAndMapsNotFound() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        BillGatewayImpl gateway = new BillGatewayImpl(builder.build());

        server.expect(requestTo(BASE + "/mock/v1/barcodes/6901234567890"))
                .andRespond(withSuccess("""
                        {"name":"牛奶","brand":"光明","itemType":"FOOD","categoryHint":"EGG_DAIRY",
                         "unit":"ml","netContent":"1000","refPrice":"12.50","shelfLifeDays":7}
                        """, MediaType.APPLICATION_JSON));
        BillQuery query = new BillQuery();
        query.setSource(PreEntrySource.BARCODE);
        query.setBarcode("6901234567890");
        BillPayload payload = gateway.fetchBill(query);
        assertThat(payload.getName()).isEqualTo("牛奶");
        assertThat(payload.getItemType()).isEqualTo(ItemType.FOOD);
        assertThat(payload.getCategoryHint()).isEqualTo(Category.EGG_DAIRY);
        assertThat(payload.getUnit()).isEqualTo(Unit.ML);
        assertThat(payload.getShelfLifeDays()).isEqualTo(7);
        server.verify();

        RestClient.Builder missingBuilder = RestClient.builder().baseUrl(BASE);
        MockRestServiceServer missingServer = MockRestServiceServer.bindTo(missingBuilder).build();
        BillGatewayImpl missingGateway = new BillGatewayImpl(missingBuilder.build());
        missingServer.expect(requestTo(BASE + "/mock/v1/barcodes/6900000000000"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        BillQuery missingQuery = new BillQuery();
        missingQuery.setSource(PreEntrySource.BARCODE);
        missingQuery.setBarcode("6900000000000");
        BizException missing = catchThrowableOfType(() -> missingGateway.fetchBill(missingQuery),
                BizException.class);
        assertThat(missing.getErrorCode()).isEqualTo(ErrorCode.BARCODE_NOT_FOUND);
    }

    @Test
    void billGatewayParsesBillListAndDetail() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        BillGatewayImpl gateway = new BillGatewayImpl(builder.build());

        server.expect(requestTo(BASE + "/mock/v1/bills?channel=PAY_BILL&payerRef=USER-1&days=7"))
                .andRespond(withSuccess("""
                        {"bills":[{"billRef":"BILL-1","merchant":"模拟超市",
                         "paidAt":"2026-12-10T18:30:00+08:00","totalAmount":"25.50","itemCount":2}]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/mock/v1/bills/BILL-1"))
                .andRespond(withSuccess("""
                        {"billRef":"BILL-1","channel":"PAY_BILL","purchaseDate":"2026-12-10",
                         "totalAmount":"25.50","itemCount":2,
                         "items":[{"rawName":"番茄","quantity":"500","unit":"g","amount":"15.00"},
                                  {"rawName":"抽纸","quantity":"2","unit":"包","amount":"10.50"}]}
                        """, MediaType.APPLICATION_JSON));

        BillQuery list = new BillQuery();
        list.setSource(PreEntrySource.PAY_BILL);
        list.setPayerRef("USER-1");
        list.setDays(7);
        BillPayload bills = gateway.fetchBill(list);
        assertThat(bills.getBills()).hasSize(1);
        assertThat(bills.getBills().get(0).getBillRef()).isEqualTo("BILL-1");
        assertThat(bills.getBills().get(0).getPaidAt()).isNotNull();

        BillQuery detail = new BillQuery();
        detail.setSource(PreEntrySource.PAY_BILL);
        detail.setBillRef("BILL-1");
        BillPayload bill = gateway.fetchBill(detail);
        assertThat(bill.getItems()).hasSize(2);
        assertThat(bill.getItems().get(0).getUnit()).isEqualTo(Unit.G);
        assertThat(bill.getItems().get(1).getUnit()).isEqualTo(Unit.PACK);
        server.verify();
    }

    @Test
    void wechatGatewayExchangesCodeAndSendsSubscribe() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        WechatGatewayImpl gateway = new WechatGatewayImpl(builder.build(),
                "mock-appid", "mock-secret", "pages/fridge/index");

        server.expect(requestTo(BASE + "/sns/jscode2session?appid=mock-appid&secret=mock-secret"
                        + "&js_code=code-1&grant_type=authorization_code"))
                .andRespond(withSuccess("{\"openid\":\"openid-1\",\"errcode\":0}",
                        MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/cgi-bin/token?grant_type=client_credential"
                        + "&appid=mock-appid&secret=mock-secret"))
                .andRespond(withSuccess("{\"access_token\":\"token-1\",\"expires_in\":7200}",
                        MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/cgi-bin/message/subscribe/send?access_token=token-1"))
                .andRespond(withSuccess("{\"errcode\":0,\"msgid\":1}", MediaType.APPLICATION_JSON));

        assertThat(gateway.exchangeCode("code-1").getOpenId()).isEqualTo("openid-1");
        assertThat(gateway.sendSubscribe("openid-1", "tpl-1",
                Map.of("thing1", "番茄等 2 项"))).isEqualTo(PushResult.SUCCESS);
        server.verify();
    }

    @Test
    void wechatGatewayMapsRejectedSubscriptionToNoQuota() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        WechatGatewayImpl gateway = new WechatGatewayImpl(builder.build(),
                "mock-appid", "mock-secret", "pages/fridge/index");

        server.expect(requestTo(BASE + "/cgi-bin/token?grant_type=client_credential"
                        + "&appid=mock-appid&secret=mock-secret"))
                .andRespond(withSuccess("{\"access_token\":\"token-1\",\"expires_in\":7200}",
                        MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/cgi-bin/message/subscribe/send?access_token=token-1"))
                .andRespond(withSuccess("{\"errcode\":43101,\"errmsg\":\"user refuse\"}",
                        MediaType.APPLICATION_JSON));
        assertThat(gateway.sendSubscribe("openid-1", "tpl-1", Map.of()))
                .isEqualTo(PushResult.NO_QUOTA);
    }

    @Test
    void llmGatewayReturnsContentOrControlledFailure() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        LlmGatewayImpl gateway = new LlmGatewayImpl(builder.build(), "mock", "");

        server.expect(requestTo(BASE + "/v1/chat/completions"))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"content":"{\\"purchaseDate\\":\\"2026-12-10\\"}"}}]}
                        """, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/v1/chat/completions"))
                .andRespond(withStatus(HttpStatus.GATEWAY_TIMEOUT));

        LlmRequest request = new LlmRequest();
        request.setKind(LlmRequest.Kind.RECEIPT);
        request.setImageBase64("aGVsbG8=");
        request.setUserContent("请识别小票");
        LlmResult ok = gateway.execute(request, null);
        assertThat(ok.isSuccess()).isTrue();
        assertThat(ok.getContent()).contains("purchaseDate");
        assertThat(gateway.execute(request, null).isSuccess()).isFalse();
        server.verify();
    }

    @Test
    void fileStoreUploadsAndTreatsMissingDeleteAsSuccess() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CosFileStore store = new CosFileStore(builder.build(), BASE);

        server.expect(requestTo(BASE + "/mock/v1/objects/receipt/1/a.jpg"))
                .andRespond(withSuccess());
        server.expect(requestTo(BASE + "/mock/v1/objects/receipt/1/a.jpg"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        ObjectKey key = store.put(new UploadSource("receipt/1/a.jpg", "image/jpeg",
                "image".getBytes(StandardCharsets.UTF_8)));
        assertThat(key.objectKey()).isEqualTo("receipt/1/a.jpg");
        store.delete("receipt/1/a.jpg");
        server.verify();
    }
}
