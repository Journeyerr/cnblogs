package com.example.stocknote.service.impl;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.PutObjectRequest;
import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.config.AppProperties;
import com.example.stocknote.service.OssService;
import javax.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@Service
public class OssServiceImpl implements OssService {

    private final AppProperties props;
    private final OSS ossClient;

    public OssServiceImpl(AppProperties props) {
        this.props = props;
        this.ossClient = new OSSClientBuilder().build(
                props.getOssEndpoint(),
                props.getOssAccessKeyId(),
                props.getOssAccessKeySecret());
    }

    @Override
    public String upload(MultipartFile file, String objectKey) {
        try (InputStream in = file.getInputStream()) {
            PutObjectRequest request = new PutObjectRequest(props.getOssBucket(), objectKey, in);
            ossClient.putObject(request);
        } catch (IOException e) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "OSS 上传失败");
        }
        String domain = props.getOssPublicDomain();
        if (domain == null || domain.isBlank()) {
            domain = props.getOssBucket() + "." + props.getOssEndpoint();
        }
        return "https://" + domain.replaceAll("^https?://", "") + "/" + objectKey;
    }

    @Override
    public void delete(String objectKey) {
        ossClient.deleteObject(props.getOssBucket(), objectKey);
    }

    @PreDestroy
    public void shutdown() {
        if (ossClient != null) ossClient.shutdown();
    }
}
