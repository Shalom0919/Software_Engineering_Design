package cn.freshchef.integration.infrastructure;

import cn.freshchef.common.api.BizException;
import cn.freshchef.common.api.ErrorCode;
import cn.freshchef.common.api.FileStore;
import cn.freshchef.common.api.ObjectKey;
import cn.freshchef.common.api.UploadSource;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * 对象存储适配器（概要设计 5.4）：实现 common.FileStore 端口，10 秒超时。
 * 课程与演示环境指向 WireMock 的对象接口；真实上线时替换为 COS SDK 实现，业务模块不感知。
 */
public class CosFileStore implements FileStore {

    private final RestClient client;
    private final String baseUrl;

    public CosFileStore(RestClient client, String baseUrl) {
        this.client = client;
        this.baseUrl = baseUrl;
    }

    @Override
    public ObjectKey put(UploadSource source) {
        try {
            client.put()
                    .uri("/mock/v1/objects/" + source.objectKey())
                    .contentType(MediaType.parseMediaType(source.contentType()))
                    .body(source.content())
                    .retrieve()
                    .toBodilessEntity();
            return new ObjectKey(source.objectKey(), baseUrl + "/mock/v1/objects/" + source.objectKey());
        } catch (RestClientException e) {
            throw new BizException(ErrorCode.STORAGE_UNAVAILABLE);
        }
    }

    @Override
    public void delete(String objectKey) {
        try {
            client.delete()
                    .uri("/mock/v1/objects/" + objectKey)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() != 404) {
                throw new BizException(ErrorCode.STORAGE_UNAVAILABLE);
            }
        } catch (RestClientException e) {
            throw new BizException(ErrorCode.STORAGE_UNAVAILABLE);
        }
    }
}
