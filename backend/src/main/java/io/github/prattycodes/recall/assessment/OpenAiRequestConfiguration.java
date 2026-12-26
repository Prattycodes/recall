package io.github.prattycodes.recall.assessment;

import java.io.IOException;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okio.BufferedSink;
import org.springframework.ai.openai.http.okhttp.OpenAiHttpClientBuilderCustomizer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "spring.ai.model.chat", havingValue = "openai")
class OpenAiRequestConfiguration {

    @Bean
    OpenAiHttpClientBuilderCustomizer preventRequestReplay() {
        // OkHttp can retry a 503 with Retry-After: 0 independently of the SDK retry setting.
        return builder -> builder.interceptor(chain -> {
            var request = chain.request();
            RequestBody body = request.body();
            if (body == null) {
                return chain.proceed(request);
            }
            var singleUse = new RequestBody() {
                @Override
                public boolean isOneShot() {
                    return true;
                }

                @Override
                public MediaType contentType() {
                    return body.contentType();
                }

                @Override
                public long contentLength() throws IOException {
                    return body.contentLength();
                }

                @Override
                public void writeTo(BufferedSink sink) throws IOException {
                    body.writeTo(sink);
                }
            };
            return chain.proceed(request.newBuilder().method(request.method(), singleUse).build());
        });
    }
}
