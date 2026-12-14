package com.healthcare.demo.sso;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import java.io.IOException;
import java.time.Duration;

/** Forwards authenticated requests to the (internal-only) clinical-triage-ui app over C2C networking. */
@RestController
public class ProxyController {

    private final RestClient client;

    public ProxyController(@Value("${ui.upstream-url}") String upstream) {
        SimpleClientHttpRequestFactory f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(Duration.ofSeconds(5));
        f.setReadTimeout(Duration.ofSeconds(180));
        this.client = RestClient.builder().baseUrl(upstream).requestFactory(f).build();
    }

    @RequestMapping("/**")
    public ResponseEntity<byte[]> proxy(HttpServletRequest req) throws IOException {
        String uri = req.getRequestURI() + (req.getQueryString() != null ? "?" + req.getQueryString() : "");
        byte[] body = StreamUtils.copyToByteArray(req.getInputStream());
        RestClient.RequestBodySpec spec = client.method(HttpMethod.valueOf(req.getMethod())).uri(uri);
        if (req.getContentType() != null) {
            spec.contentType(MediaType.parseMediaType(req.getContentType()));
        }
        if (body.length > 0) {
            spec.body(body);
        }
        return spec.exchange((request, response) -> {
            ResponseEntity.BodyBuilder out = ResponseEntity.status(response.getStatusCode());
            MediaType ct = response.getHeaders().getContentType();
            if (ct != null) {
                out.contentType(ct);
            }
            return out.body(StreamUtils.copyToByteArray(response.getBody()));
        });
    }
}
