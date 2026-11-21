package com.infy.unitedair.config;

//package com.infy.config;
//
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.SocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.List;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;

@Configuration
public class SSLConfig {

@Value("${app.proxy.enabled:false}")
private boolean proxyEnabled;

/** Corporate proxy host (e.g. agblrproxy.ad.infosys.com). */
@Value("${app.proxy.host:}")
private String proxyHost;

/** Proxy port used for HTTPS (CONNECT tunnelling) requests. */
@Value("${app.proxy.https-port:443}")
private int httpsProxyPort;

/** Proxy port used for plain HTTP requests. */
@Value("${app.proxy.http-port:80}")
private int httpProxyPort;

/**
 * Bypasses SSL certificate validation AND routes outbound calls through the
 * corporate proxy. Development use only.
 *
 * Root cause (SSL): Corporate proxies (e.g., Infosys Zscaler) perform SSL
 * inspection by intercepting HTTPS connections and re-signing with the corporate
 * root CA. Java's default truststore (cacerts) does not include this corporate CA,
 * causing the PKIX path building failure.
 *
 * Root cause (proxy): The JVM does not pick up the corporate proxy automatically,
 * so outbound calls to https://models.github.ai must be tunnelled through it.
 *
 * Fix: Register a custom TrustManager that accepts all certificates, attach a
 * ProxySelector that sends HTTPS through the corporate proxy, and wire the
 * resulting HttpClient into Spring AI's RestClient via RestClientCustomizer.
 *
 * WARNING: Do NOT use this in production.
 */
@Bean
public RestClientCustomizer insecureRestClientCustomizer() throws Exception {
    TrustManager[] trustAllCerts = new TrustManager[] {
        new X509TrustManager() {
            public X509Certificate[] getAcceptedIssuers() {
                return new X509Certificate[0];
            }
            public void checkClientTrusted(X509Certificate[] chain, String authType) {
            }
            public void checkServerTrusted(X509Certificate[] chain, String authType) {
            }
        }
    };

    SSLContext sslContext = SSLContext.getInstance("TLS");
    sslContext.init(null, trustAllCerts, new SecureRandom());

    HttpClient.Builder clientBuilder = HttpClient.newBuilder()
            .sslContext(sslContext);

    if (proxyEnabled && proxyHost != null && !proxyHost.isBlank()) {
        // Route HTTPS via the corporate proxy (CONNECT tunnel); plain HTTP via its HTTP port.
        Proxy httpsProxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(proxyHost, httpsProxyPort));
        Proxy httpProxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(proxyHost, httpProxyPort));

        ProxySelector proxySelector = new ProxySelector() {
            @Override
            public List<Proxy> select(URI uri) {
                if ("https".equalsIgnoreCase(uri.getScheme())) {
                    return List.of(httpsProxy);
                }
                return List.of(httpProxy);
            }

            @Override
            public void connectFailed(URI uri, SocketAddress sa, IOException ioe) {
                // Fall back to a direct connection if the proxy is unreachable.
            }
        };
        clientBuilder.proxy(proxySelector);
    }

    HttpClient httpClient = clientBuilder.build();

    return restClientBuilder -> restClientBuilder
            .requestFactory(new JdkClientHttpRequestFactory(httpClient));
}
}
